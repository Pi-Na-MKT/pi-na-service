package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.BoardColumn;
import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.entities.CardActivity;
import com.pina.mkt_api.entities.Tag;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.enums.ActivityType;
import com.pina.mkt_api.events.CardCompletedEvent;
import com.pina.mkt_api.events.CardCreatedEvent;
import com.pina.mkt_api.events.CardMovedEvent;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.BoardColumnRepository;
import com.pina.mkt_api.repositories.BoardRepository;
import com.pina.mkt_api.repositories.CardRepository;
import com.pina.mkt_api.repositories.TagRepository;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CardService {

    private final CardRepository cardRepository;
    private final BoardColumnRepository columnRepository;
    private final UserRepository userRepository;
    private final BoardRepository boardRepository;
    private final SecurityUtils securityUtils;
    private final ApplicationEventPublisher eventPublisher;
    private final TagRepository tagRepository;
    private final CardActivityService activityService;

    @Nullable
    private final CalendarIntegration calendarIntegration;

    public CardService(CardRepository cardRepository, BoardColumnRepository columnRepository,
                       UserRepository userRepository, BoardRepository boardRepository,
                       SecurityUtils securityUtils, ApplicationEventPublisher eventPublisher,
                       TagRepository tagRepository, CardActivityService activityService,
                       @Autowired(required = false) CalendarIntegration calendarIntegration) {
        this.cardRepository = cardRepository;
        this.columnRepository = columnRepository;
        this.userRepository = userRepository;
        this.boardRepository = boardRepository;
        this.securityUtils = securityUtils;
        this.eventPublisher = eventPublisher;
        this.tagRepository = tagRepository;
        this.activityService = activityService;
        this.calendarIntegration = calendarIntegration;
    }

    public Card createCard(Long columnId, Card card, List<Long> assignedUserIds, List<Long> tagIds) {
        BoardColumn column = columnRepository.findById(columnId)
                .orElseThrow(() -> new ResourceNotFoundException("Coluna não encontrada"));

        // Garante que o usuário só cria cards em boards a que pertence (evita IDOR - OWASP A01).
        Long ownerBoardId = column.getBoard().getId();
        if (!securityUtils.isAdmin()
                && !boardRepository.existsByIdAndUsersEmail(ownerBoardId, securityUtils.getAuthenticatedEmail())) {
            throw new ResourceNotFoundException("Coluna não encontrada");
        }

        card.setColumn(column);

        if (assignedUserIds != null && !assignedUserIds.isEmpty()) {
            Long boardId = column.getBoard().getId();
            validateBoardMembership(boardId, assignedUserIds);
            card.setAssignedUsers(userRepository.findAllById(assignedUserIds));
        }

        if (tagIds != null && !tagIds.isEmpty()) {
            card.setTags(findBoardTags(ownerBoardId, tagIds));
        }

        Card saved = cardRepository.save(card);
        activityService.record(saved, ActivityType.CREATED, null);
        eventPublisher.publishEvent(new CardCreatedEvent(this, saved));
        return saved;
    }

    public List<Card> findAllCards() {
        if (securityUtils.isAdmin()) {
            return cardRepository.findAll();
        }
        return cardRepository.findAccessibleByUserEmail(securityUtils.getAuthenticatedEmail());
    }

    public List<Card> findByColumn(Long columnId) {
        if (!securityUtils.isAdmin()) {
            BoardColumn column = columnRepository.findById(columnId)
                    .orElseThrow(() -> new ResourceNotFoundException("Coluna não encontrada"));
            Long boardId = column.getBoard().getId();
            if (!boardRepository.existsByIdAndUsersEmail(boardId, securityUtils.getAuthenticatedEmail())) {
                throw new ResourceNotFoundException("Coluna não encontrada");
            }
        }
        return cardRepository.findByColumnId(columnId);
    }

    public Card findById(Long id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card não encontrado"));

        if (!securityUtils.isAdmin() &&
                cardRepository.countCardAccessForUser(id, securityUtils.getAuthenticatedEmail()) == 0) {
            throw new ResourceNotFoundException("Card não encontrado");
        }

        return card;
    }

    public Card updateCard(Long id, Card updatedCard, List<Long> assignedUserIds, List<Long> tagIds, boolean clearDueDate) {
        Card existingCard = findById(id);
        Long boardId = existingCard.getColumn().getBoard().getId();

        // Guarda o estado anterior para registrar no histórico só o que realmente mudou.
        boolean wasCompleted = Boolean.TRUE.equals(existingCard.getCompleted());
        List<User> previousUsers = copyOf(existingCard.getAssignedUsers());
        List<Tag> previousTags = copyOf(existingCard.getTags());

        if (updatedCard.getTitle() != null) existingCard.setTitle(updatedCard.getTitle());
        if (updatedCard.getDescription() != null) existingCard.setDescription(updatedCard.getDescription());
        if (updatedCard.getPriority() != null) existingCard.setPriority(updatedCard.getPriority());
        if (updatedCard.getPosition() != null) existingCard.setPosition(updatedCard.getPosition());
        if (updatedCard.getDueDate() != null) existingCard.setDueDate(updatedCard.getDueDate());
        if (clearDueDate) existingCard.setDueDate(null);
        if (updatedCard.getIsActive() != null) existingCard.setIsActive(updatedCard.getIsActive());

        if (updatedCard.getCompleted() != null) existingCard.setCompleted(updatedCard.getCompleted());
        boolean isCompleted = Boolean.TRUE.equals(existingCard.getCompleted());

        if (assignedUserIds != null) {
            if (!assignedUserIds.isEmpty()) {
                validateBoardMembership(boardId, assignedUserIds);
            }
            existingCard.setAssignedUsers(userRepository.findAllById(assignedUserIds));
        }

        if (tagIds != null) {
            existingCard.setTags(tagIds.isEmpty() ? new ArrayList<>() : findBoardTags(boardId, tagIds));
        }

        Card saved = cardRepository.save(existingCard);

        if (!wasCompleted && isCompleted) {
            activityService.record(saved, ActivityType.COMPLETED, null);
            eventPublisher.publishEvent(new CardCompletedEvent(this, saved));
        } else if (wasCompleted && !isCompleted) {
            activityService.record(saved, ActivityType.REOPENED, null);
        }
        if (assignedUserIds != null) {
            recordChanges(saved, previousUsers, saved.getAssignedUsers(), User::getId, User::getName,
                    ActivityType.ASSIGNEE_ADDED, ActivityType.ASSIGNEE_REMOVED);
        }
        if (tagIds != null) {
            recordChanges(saved, previousTags, saved.getTags(), Tag::getId, Tag::getName,
                    ActivityType.TAG_ADDED, ActivityType.TAG_REMOVED);
        }
        return saved;
    }

    // A transação garante que a nova posição do card e a renumeração dos outros sejam salvas juntas.
    @Transactional
    public Card moveCard(Long id, Long columnId, Integer position) {
        Card card = findById(id);

        BoardColumn targetColumn = columnRepository.findById(columnId)
                .orElseThrow(() -> new ResourceNotFoundException("Coluna de destino não encontrada com o ID: " + columnId));

        if (!card.getColumn().getBoard().getId().equals(targetColumn.getBoard().getId())) {
            throw new BusinessRuleException("Não é possível mover um card para uma coluna de outro board.");
        }

        Long fromColumnId = card.getColumn().getId();
        boolean changedColumn = !fromColumnId.equals(targetColumn.getId());

        // Coluna de destino sem o card movido, na ordem atual; o card entra no índice pedido.
        // O índice vem da tela, que só mostra os cards ativos, então o limite é a quantidade de ativos.
        List<Card> targetCards = cardsInOrder(targetColumn.getId(), card.getId());
        long activeCount = targetCards.stream().filter(c -> !Boolean.FALSE.equals(c.getIsActive())).count();
        int index = (int) Math.max(0, Math.min(position, activeCount));
        targetCards.add(index, card);
        card.setColumn(targetColumn);

        List<Card> changed = new ArrayList<>(renumber(targetCards));
        if (changedColumn) {
            changed.addAll(renumber(cardsInOrder(fromColumnId, card.getId())));
        }
        changed.remove(card);
        if (!changed.isEmpty()) cardRepository.saveAll(changed);

        Card saved = cardRepository.save(card);
        // Reordenar dentro da mesma coluna não entra no histórico.
        if (changedColumn) {
            activityService.record(saved, ActivityType.MOVED, targetColumn.getName());
        }
        eventPublisher.publishEvent(new CardMovedEvent(this, saved, fromColumnId));
        return saved;
    }

    public List<CardActivity> findActivities(Long cardId) {
        findById(cardId);
        return activityService.findByCardId(cardId);
    }

    public void deleteCard(Long id) {
        cardRepository.delete(findById(id));
    }

    // Tira dos cards do board as pessoas que saíram dele. Sem isso, o card ficaria com um
    // responsável que não é membro e a edição do card seria recusada.
    // Chamado por BoardService.update, que já confere o acesso ao board.
    @Transactional
    public void unassignFromBoard(Long boardId, Collection<Long> userIds) {
        for (Card card : cardRepository.findByBoardIdAndAssignedUserIds(boardId, userIds)) {
            List<User> removed = card.getAssignedUsers().stream()
                    .filter(user -> userIds.contains(user.getId()))
                    .toList();
            card.getAssignedUsers().removeAll(removed);
            Card saved = cardRepository.save(card);
            removed.forEach(user -> activityService.record(saved, ActivityType.ASSIGNEE_REMOVED, user.getName()));
        }
    }

    // Corrige cards antigos, de antes de unassignFromBoard. Roda ao subir a aplicação, sem
    // usuário autenticado, por isso não registra atividade no histórico.
    @Transactional
    public int removeAssigneesOutsideBoard() {
        List<Card> cards = cardRepository.findWithAssigneesOutsideBoard();
        for (Card card : cards) {
            List<User> members = card.getColumn().getBoard().getUsers();
            card.getAssignedUsers().removeIf(user -> !members.contains(user));
        }
        cardRepository.saveAll(cards);
        return cards.size();
    }

    public Card createGoogleCalendarEvent(Long id) {
        Card card = findById(id);

        if (card.getDueDate() == null) {
            throw new BusinessRuleException("O card precisa ter um prazo definido para criar um evento no calendário.");
        }

        String calendarId = card.getColumn().getBoard().getCompany().getGoogleCalendarId();
        if (calendarId == null) {
            throw new BusinessRuleException("A empresa deste card não possui calendário vinculado. Crie o calendário da empresa primeiro.");
        }

        if (card.getGoogleCalendarEventId() != null) {
            throw new BusinessRuleException("Este card já possui um evento vinculado no Google Calendar.");
        }

        if (calendarIntegration == null) {
            throw new BusinessRuleException("Integração com Google Calendar não está configurada.");
        }

        try {
            String eventId = calendarIntegration.createEventForCard(calendarId, card);
            card.setGoogleCalendarEventId(eventId);
            return cardRepository.save(card);
        } catch (Exception e) {
            throw new BusinessRuleException("Erro ao criar evento no Google Calendar: " + e.getMessage());
        }
    }

    // Cards da coluna, sem o card informado, na ordem em que aparecem no board.
    // Os inativos (escondidos na tela) vão para o fim, para não deslocar a posição dos visíveis.
    private List<Card> cardsInOrder(Long columnId, Long excludedCardId) {
        return cardRepository.findByColumnId(columnId).stream()
                .filter(c -> !c.getId().equals(excludedCardId))
                .sorted(Comparator
                        .comparing((Card c) -> Boolean.FALSE.equals(c.getIsActive()))
                        .thenComparing(Card::getPosition, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Card::getId))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    // Numera as posições a partir de 0, na ordem da lista, e devolve só os cards cuja posição mudou.
    private List<Card> renumber(List<Card> cards) {
        List<Card> changed = new ArrayList<>();
        for (int i = 0; i < cards.size(); i++) {
            Card c = cards.get(i);
            if (!Integer.valueOf(i).equals(c.getPosition())) {
                c.setPosition(i);
                changed.add(c);
            }
        }
        return changed;
    }

    // Só aceita tags do próprio board do card.
    private List<Tag> findBoardTags(Long boardId, List<Long> tagIds) {
        List<Tag> tags = tagRepository.findAllById(tagIds);
        boolean allFromBoard = tags.size() == tagIds.stream().distinct().count()
                && tags.stream().allMatch(t -> t.getBoard().getId().equals(boardId));
        if (!allFromBoard) {
            throw new BusinessRuleException("Uma ou mais tags não pertencem a este board.");
        }
        return new ArrayList<>(tags);
    }

    // Compara a lista anterior com a nova e grava uma atividade para cada item adicionado ou removido.
    private <T> void recordChanges(Card card, List<T> before, List<T> after,
                                   Function<T, Long> idOf, Function<T, String> nameOf,
                                   ActivityType addedType, ActivityType removedType) {
        Map<Long, T> beforeById = before.stream().collect(Collectors.toMap(idOf, Function.identity(), (a, b) -> a));
        Map<Long, T> afterById = copyOf(after).stream().collect(Collectors.toMap(idOf, Function.identity(), (a, b) -> a));

        afterById.forEach((itemId, item) -> {
            if (!beforeById.containsKey(itemId)) activityService.record(card, addedType, nameOf.apply(item));
        });
        beforeById.forEach((itemId, item) -> {
            if (!afterById.containsKey(itemId)) activityService.record(card, removedType, nameOf.apply(item));
        });
    }

    private static <T> List<T> copyOf(List<T> list) {
        return list == null ? new ArrayList<>() : list.stream().filter(Objects::nonNull).collect(Collectors.toList());
    }

    private void validateBoardMembership(Long boardId, List<Long> userIds) {
        List<Long> memberIds = boardRepository.findMemberIdsByBoardId(boardId);
        List<Long> nonMembers = userIds.stream().filter(uid -> !memberIds.contains(uid)).toList();
        if (!nonMembers.isEmpty()) {
            throw new BusinessRuleException("Os seguintes usuários não são membros deste board: " + nonMembers);
        }
    }
}
