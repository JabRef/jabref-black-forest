package org.jabref.logic.ai.chatting;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jabref.logic.ai.chatting.repositories.ChatHistoryRepository;
<<<<<<< HEAD
=======
import org.jabref.logic.ai.chatting.util.ChatHistoryUtils;
import org.jabref.logic.formatter.bibtexfields.KeywordSeparatorMigration;
>>>>>>> 12ba8f54c0 (Fix group color updates not notifying descendants (#17797))
import org.jabref.model.ai.chatting.ChatIdentifier;
import org.jabref.model.ai.chatting.ChatMessage;
import org.jabref.model.ai.chatting.ChatType;
import org.jabref.model.database.BibDatabase;
import org.jabref.model.database.BibDatabaseContext;
import org.jabref.model.entry.BibEntry;
import org.jabref.model.groups.AllEntriesGroup;
import org.jabref.model.groups.ExplicitGroup;
import org.jabref.model.groups.GroupHierarchyType;
import org.jabref.model.groups.GroupTreeNode;
import org.jabref.model.metadata.MetaData;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryChatHistoryCacheTest {

    private static final String LIBRARY_ID = "test-lib-id";

    private FakeChatHistoryRepository fakeRepository;
    private InMemoryChatHistoryCache cache;

    private BibDatabaseContext databaseContext;

    @BeforeEach
    void setUp() {
        fakeRepository = new FakeChatHistoryRepository();
        cache = new InMemoryChatHistoryCache(fakeRepository);

        MetaData metaData = new MetaData();
        metaData.setAiLibraryId(LIBRARY_ID);
        BibDatabase database = new BibDatabase();
        databaseContext = new BibDatabaseContext(database, metaData);
    }

    @Test
    void getForEntryReturnsNonNullList() {
        BibEntry entry = new BibEntry().withCitationKey("Smith2024");
        databaseContext.getDatabase().insertEntry(entry);

        assertNotNull(cache.getForEntry(databaseContext, entry));
    }

    @Test
    void getForEntryReturnsSameInstanceOnSecondCall() {
        BibEntry entry = new BibEntry().withCitationKey("Smith2024");
        databaseContext.getDatabase().insertEntry(entry);

        var first = cache.getForEntry(databaseContext, entry);
        var second = cache.getForEntry(databaseContext, entry);

        assertSame(first, second);
    }

    @Test
    void getForEntryLoadsExistingMessagesFromRepository() {
        BibEntry entry = new BibEntry().withCitationKey("Jones2024");
        databaseContext.getDatabase().insertEntry(entry);

        ChatIdentifier id = new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Jones2024");
        ChatMessage msg = ChatMessage.userMessage(Instant.ofEpochMilli(1000), "pre-existing");
        fakeRepository.addMessage(id, msg);

        var history = cache.getForEntry(databaseContext, entry);

        assertEquals(1, history.size());
        assertEquals("pre-existing", history.getFirst().content());
    }

    @Test
    void closeFlushesEntryChatsToRepository() {
        BibEntry entry = new BibEntry().withCitationKey("Flush2024");
        databaseContext.getDatabase().insertEntry(entry);

        var history = cache.getForEntry(databaseContext, entry);
        history.add(ChatMessage.userMessage("new message"));

        cache.close();

        ChatIdentifier id = new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Flush2024");
        List<ChatMessage> persisted = fakeRepository.getAllMessages(id);
        assertEquals(1, persisted.size());
        assertEquals("new message", persisted.getFirst().content());
    }

    @Test
    void closeSkipsEntriesRemovedFromDatabase() {
        BibEntry entry = new BibEntry().withCitationKey("Deleted2024");
        databaseContext.getDatabase().insertEntry(entry);

        var history = cache.getForEntry(databaseContext, entry);
        history.add(ChatMessage.userMessage("should not be persisted"));

        databaseContext.getDatabase().removeEntry(entry);

        cache.close();

        ChatIdentifier id = new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Deleted2024");
        assertTrue(fakeRepository.getAllMessages(id).isEmpty());
    }

    @Test
    void getForGroupReturnsSameInstanceOnSecondCall() {
        GroupTreeNode group = GroupTreeNode.fromGroup(new AllEntriesGroup("All Entries"));
        databaseContext.getMetaData().setGroups(group);

        var first = cache.getForGroup(databaseContext, group);
        var second = cache.getForGroup(databaseContext, group);

        assertSame(first, second);
    }

    @Test
    void closeFlushesGroupChatsToRepository() {
        GroupTreeNode root = GroupTreeNode.fromGroup(new AllEntriesGroup("All Entries"));
        databaseContext.getMetaData().setGroups(root);

        var history = cache.getForGroup(databaseContext, root);
        history.add(ChatMessage.userMessage("group message"));

        cache.close();

        ChatIdentifier id = new ChatIdentifier(LIBRARY_ID, ChatType.WITH_GROUP, "All Entries");
        List<ChatMessage> persisted = fakeRepository.getAllMessages(id);
        assertEquals(1, persisted.size());
        assertEquals("group message", persisted.getFirst().content());
    }

<<<<<<< HEAD
=======
    @Test
        // [utest->req~ai.chat.groups.separator-migration-preserves-history~1]
    void nestedGroupChatKeepsPendingMessagesDuringSeparatorMigration() {
        cache.close();
        cache = new InMemoryChatHistoryCache(fakeRepository, 60_000);
        GroupTreeNode root = GroupTreeNode.fromGroup(new AllEntriesGroup("All Entries"));
        GroupTreeNode parent = root.addSubgroup(new ExplicitGroup("Projects", GroupHierarchyType.INDEPENDENT, ','));
        GroupTreeNode nested = parent.addSubgroup(new ExplicitGroup("Paper A", GroupHierarchyType.INDEPENDENT, ','));
        MetaData metaData = databaseContext.getMetaData();
        metaData.setGroups(root);

        var history = cache.getForGroup(databaseContext, nested);
        history.add(ChatMessage.userMessage("before migration"));

        KeywordSeparatorMigration.migrateGroupSeparators(metaData, ';');

        assertSame(history, cache.getForGroup(databaseContext, nested));
        history.add(ChatMessage.userMessage("after migration"));
        cache.close();

        ChatIdentifier id = new ChatIdentifier(LIBRARY_ID, ChatType.WITH_GROUP, "Paper A");
        assertEquals(List.of("before migration", "after migration"),
                fakeRepository.getAllMessages(id).stream().map(ChatMessage::content).toList());
    }

    @Test
    void deletedGroupIsNotPersistedByDelayedSave() {
        cache.close();
        cache = new InMemoryChatHistoryCache(fakeRepository, 60_000);
        GroupTreeNode root = GroupTreeNode.fromGroup(new AllEntriesGroup("Deleted group"));
        databaseContext.getMetaData().setGroups(root);
        var history = cache.getForGroup(databaseContext, root);

        history.add(ChatMessage.userMessage("not persisted"));
        databaseContext.getMetaData().clearGroups();
        cache.close();

        assertEquals(List.of(), fakeRepository.getAllMessages(
                new ChatIdentifier(LIBRARY_ID, ChatType.WITH_GROUP, "Deleted group")));
    }

    @Test
    void entryDeletedWhileAnotherChatCommitsIsNotWritten() throws InterruptedException {
        BibEntry first = new BibEntry().withCitationKey("Blocking2024");
        BibEntry deleted = new BibEntry().withCitationKey("Queued2024");
        databaseContext.getDatabase().insertEntries(first, deleted);
        var firstHistory = cache.getForEntry(databaseContext, first);
        var deletedHistory = cache.getForEntry(databaseContext, deleted);
        fakeRepository.blockCommits = true;

        try {
            firstHistory.add(ChatMessage.userMessage("kept"));
            assertTrue(fakeRepository.commitStarted.await(3, TimeUnit.SECONDS));
            deletedHistory.add(ChatMessage.userMessage("not persisted"));
            databaseContext.getDatabase().removeEntry(deleted);
            deletedHistory.add(ChatMessage.userMessage("late response"));
        } finally {
            fakeRepository.blockCommits = false;
            fakeRepository.commitPermit.release();
        }

        cache.close();
        assertEquals(List.of(), fakeRepository.getAllMessages(
                new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Queued2024")));
    }

    @Test
    void loadingAnotherChatDoesNotWaitForStorageOrBlockEdits() throws InterruptedException, ExecutionException, TimeoutException {
        BibEntry first = new BibEntry().withCitationKey("First2024");
        BibEntry second = new BibEntry().withCitationKey("Second2024");
        databaseContext.getDatabase().insertEntries(first, second);
        var firstHistory = cache.getForEntry(databaseContext, first);
        fakeRepository.blockReads = true;

        try {
            var loading = cache.getForEntryAsync(databaseContext, second);
            assertTrue(fakeRepository.readStarted.await(3, TimeUnit.SECONDS));
            CompletableFuture.runAsync(() -> firstHistory.add(ChatMessage.userMessage("while loading")))
                             .get(3, TimeUnit.SECONDS);
            assertFalse(loading.isDone());
        } finally {
            fakeRepository.blockReads = false;
            fakeRepository.readPermit.release();
        }

        cache.close();
        assertEquals(List.of("while loading"), fakeRepository.getAllMessages(
                new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "First2024")).stream().map(ChatMessage::content).toList());
    }

    @Test
    void cancellingOneLoadDoesNotCancelAnotherConsumer() throws InterruptedException, ExecutionException, TimeoutException {
        BibEntry entry = new BibEntry().withCitationKey("Shared2024");
        databaseContext.getDatabase().insertEntry(entry);
        fakeRepository.blockReads = true;
        CompletableFuture<?> cancelled = cache.getForEntryAsync(databaseContext, entry);
        var retained = cache.getForEntryAsync(databaseContext, entry);

        try {
            assertTrue(fakeRepository.readStarted.await(3, TimeUnit.SECONDS));
            cancelled.cancel(false);
        } finally {
            fakeRepository.blockReads = false;
            fakeRepository.readPermit.release();
        }

        assertSame(retained.get(3, TimeUnit.SECONDS), cache.getForEntry(databaseContext, entry));
    }

    @Test
    void cacheRetentionIsBoundedWhileLiveHistoriesRemainShared() {
        cache.close();
        cache = new InMemoryChatHistoryCache(fakeRepository, 60_000, 1);
        BibEntry first = new BibEntry().withCitationKey("First2024");
        BibEntry second = new BibEntry().withCitationKey("Second2024");
        databaseContext.getDatabase().insertEntries(first, second);
        var firstHistory = cache.getForEntry(databaseContext, first);
        var secondHistory = cache.getForEntry(databaseContext, second);

        assertEquals(1, cache.retainedChatCount());
        assertSame(firstHistory, cache.getForEntry(databaseContext, first));
        assertSame(secondHistory, cache.getForEntry(databaseContext, second));
    }

    @Test
    void growingHistoryUpdatesItsCacheWeightWithoutLosingPendingChanges() {
        cache.close();
        cache = new InMemoryChatHistoryCache(fakeRepository, 60_000, 1);
        BibEntry entry = new BibEntry().withCitationKey("Growing2024");
        databaseContext.getDatabase().insertEntry(entry);
        var history = cache.getForEntry(databaseContext, entry);

        history.addAll(ChatMessage.userMessage("first"), ChatMessage.userMessage("second"));

        assertEquals(0, cache.retainedChatCount());
        assertSame(history, cache.getForEntry(databaseContext, entry));
        cache.close();
        assertEquals(List.of("first", "second"), fakeRepository.getAllMessages(
                new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Growing2024")).stream().map(ChatMessage::content).toList());
    }

    @Test
    void historyWithoutAnIdentifierSurvivesCachePressureUntilShutdown() {
        cache.close();
        cache = new InMemoryChatHistoryCache(fakeRepository, 60_000, 0);
        BibEntry entry = new BibEntry();
        databaseContext.getDatabase().insertEntry(entry);
        cache.getForEntry(databaseContext, entry).add(ChatMessage.userMessage("unsaved"));
        assertEquals(0, cache.retainedChatCount());

        entry.setCitationKey("Valid2024");
        cache.close();

        assertEquals(List.of("unsaved"), fakeRepository.getAllMessages(
                new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Valid2024")).stream().map(ChatMessage::content).toList());
    }

    @Test
    void failedWriteSurvivesCachePressureAndRetriesAtShutdown() throws InterruptedException {
        cache.close();
        cache = new InMemoryChatHistoryCache(fakeRepository, 30, 0);
        BibEntry entry = new BibEntry().withCitationKey("Retry2024");
        databaseContext.getDatabase().insertEntry(entry);
        fakeRepository.failing = true;
        cache.getForEntry(databaseContext, entry).add(ChatMessage.userMessage("retry"));
        assertTrue(fakeRepository.awaitFailedAttempt());
        assertEquals(0, cache.retainedChatCount());

        fakeRepository.failing = false;
        cache.close();

        assertEquals(List.of("retry"), fakeRepository.getAllMessages(
                new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Retry2024")).stream().map(ChatMessage::content).toList());
    }

    @Test
    void releasingLibraryDropsRetentionAndPreservesPendingEditsAndLateResponses() {
        cache.close();
        cache = new InMemoryChatHistoryCache(fakeRepository, 60_000);
        BibEntry entry = new BibEntry().withCitationKey("Released2024");
        databaseContext.getDatabase().insertEntry(entry);
        var history = cache.getForEntry(databaseContext, entry);
        history.add(ChatMessage.userMessage("pending"));

        cache.releaseLibrary(databaseContext);
        assertEquals(0, cache.retainedChatCount());
        history.add(ChatMessage.userMessage("late response"));
        assertEquals(0, cache.retainedChatCount());
        cache.close();

        assertEquals(List.of("pending", "late response"), fakeRepository.getAllMessages(
                new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Released2024")).stream().map(ChatMessage::content).toList());
    }

    @Test
    void releasingLibraryKeepsAnotherLibraryCached() {
        BibDatabaseContext otherContext = new BibDatabaseContext();
        otherContext.getMetaData().setAiLibraryId("other-library");
        BibEntry entry = new BibEntry().withCitationKey("Released2024");
        BibEntry otherEntry = new BibEntry().withCitationKey("Retained2024");
        databaseContext.getDatabase().insertEntry(entry);
        otherContext.getDatabase().insertEntry(otherEntry);
        cache.getForEntry(databaseContext, entry);
        var otherHistory = cache.getForEntry(otherContext, otherEntry);

        cache.releaseLibrary(databaseContext);

        assertEquals(1, cache.retainedChatCount());
        assertSame(otherHistory, cache.getForEntry(otherContext, otherEntry));
    }

    @Test
    void unchangedLibraryDoesNotRepeatIdentifierValidationOnChatEdits() {
        BibDatabase database = spy(databaseContext.getDatabase());
        databaseContext = new BibDatabaseContext(database, databaseContext.getMetaData());
        BibEntry entry = new BibEntry().withCitationKey("Indexed2024");
        database.insertEntry(entry);
        var history = cache.getForEntry(databaseContext, entry);

        history.add(ChatMessage.userMessage("first"));
        history.add(ChatMessage.userMessage("second"));
        history.removeLast();

        verify(database, times(1)).getNumberOfCitationKeyOccurrences("Indexed2024");
    }

    @Test
    void addingDuplicateInvalidatesIdentifierValidation() {
        cache.close();
        cache = new InMemoryChatHistoryCache(fakeRepository, 60_000);
        BibEntry entry = new BibEntry().withCitationKey("Duplicate2024");
        databaseContext.getDatabase().insertEntry(entry);
        var history = cache.getForEntry(databaseContext, entry);

        databaseContext.getDatabase().insertEntry(new BibEntry().withCitationKey("Duplicate2024"));
        history.add(ChatMessage.userMessage("not persisted"));
        cache.close();

        assertEquals(List.of(), fakeRepository.getAllMessages(
                new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Duplicate2024")));
    }

    @Test
    void changingLibraryIdInvalidatesIdentifierValidation() {
        cache.close();
        cache = new InMemoryChatHistoryCache(fakeRepository, 60_000);
        BibEntry entry = new BibEntry().withCitationKey("Moved2024");
        databaseContext.getDatabase().insertEntry(entry);
        var history = cache.getForEntry(databaseContext, entry);
        history.add(ChatMessage.userMessage("first"));

        databaseContext.getMetaData().setAiLibraryId("new-library");
        history.add(ChatMessage.userMessage("second"));
        cache.close();

        assertEquals(List.of(), fakeRepository.getAllMessages(
                new ChatIdentifier(LIBRARY_ID, ChatType.WITH_ENTRY, "Moved2024")));
        assertEquals(List.of("first", "second"), fakeRepository.getAllMessages(
                new ChatIdentifier("new-library", ChatType.WITH_ENTRY, "Moved2024")).stream().map(ChatMessage::content).toList());
    }

>>>>>>> 12ba8f54c0 (Fix group color updates not notifying descendants (#17797))
    /// Minimal in-memory implementation of [ChatHistoryRepository] used for testing.
    private static class FakeChatHistoryRepository implements ChatHistoryRepository {

        private final Map<String, List<ChatMessage>> store = new HashMap<>();

        private String key(ChatIdentifier id) {
            return id.libraryId() + "/" + id.chatType() + "/" + id.chatName();
        }

        @Override
        public void addMessage(ChatIdentifier chatIdentifier, ChatMessage chatMessage) {
            store.computeIfAbsent(key(chatIdentifier), _ -> new ArrayList<>()).add(chatMessage);
        }

        @Override
        public void deleteMessage(ChatIdentifier chatIdentifier, String id) {
            store.getOrDefault(key(chatIdentifier), List.of()).removeIf(m -> m.id().equals(id));
        }

        @Override
        public void clear(ChatIdentifier chatIdentifier) {
            store.put(key(chatIdentifier), new ArrayList<>());
        }

        @Override
        public List<ChatMessage> getAllMessages(ChatIdentifier chatIdentifier) {
            return store.getOrDefault(key(chatIdentifier), List.of());
        }

        @Override
        public boolean isEmpty(ChatIdentifier chatIdentifier) {
            return getAllMessages(chatIdentifier).isEmpty();
        }

        @Override
        public int size(ChatIdentifier chatIdentifier) {
            return getAllMessages(chatIdentifier).size();
        }
    }
}
