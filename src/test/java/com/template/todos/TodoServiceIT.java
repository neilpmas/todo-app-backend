package com.template.todos;

import com.template.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class TodoServiceIT extends AbstractIntegrationTest {

    @Autowired
    private TodoService todoService;

    @Autowired
    private TodoRepository todoRepository;

    @BeforeEach
    void setUp() {
        todoRepository.deleteAll().block();
    }

    @Test
    void testCreateTodo() {
        String userId = "user-1";
        String title = "Test Todo";

        StepVerifier.create(todoService.createTodo(userId, title))
            .assertNext(todo -> {
                assertThat(todo.id()).isNotNull();
                assertThat(todo.userId()).isEqualTo(userId);
                assertThat(todo.title()).isEqualTo(title);
                assertThat(todo.completedAt()).isNull();
                assertThat(todo.createdAt()).isNotNull();
            })
            .verifyComplete();
    }

    @Test
    void testGetTodos() {
        String userId1 = "user-1";
        String userId2 = "user-2";

        todoService.createTodo(userId1, "Todo 1").block();
        todoService.createTodo(userId1, "Todo 2").block();
        todoService.createTodo(userId2, "Todo 3").block();

        StepVerifier.create(todoService.getTodos(userId1))
            .expectNextCount(2)
            .verifyComplete();
    }

    @Test
    void testGetTodosReturnsOldestFirst() {
        String userId = "user-1";
        Instant now = Instant.now();
        // Saved newest first, so insertion order and creation order differ.
        todoRepository.save(new Todo(null, userId, "Second", null, now)).block();
        todoRepository.save(new Todo(null, userId, "First", null, now.minusSeconds(60))).block();

        StepVerifier.create(todoService.getTodos(userId).map(Todo::title))
            .expectNext("First", "Second")
            .verifyComplete();
    }

    @Test
    void testDatabaseRejectsABlankTitle() {
        // Saved through the repository, so TodoTitle doesn't run: this is the CHECK constraint.
        StepVerifier.create(todoRepository.save(new Todo(null, "user-1", " \t ", null, Instant.now())))
            .expectError(DataIntegrityViolationException.class)
            .verify();
    }

    @Test
    void testDatabaseRejectsATitleOverTheLimit() {
        StepVerifier.create(todoRepository.save(new Todo(null, "user-1", "x".repeat(501), null, Instant.now())))
            .expectError(DataIntegrityViolationException.class)
            .verify();
    }

    @Test
    void testDatabaseAcceptsATitleAtTheLimit() {
        StepVerifier.create(todoRepository.save(new Todo(null, "user-1", "x".repeat(500), null, Instant.now())))
            .expectNextCount(1)
            .verifyComplete();
    }

    @Test
    void testCompleteTodo() {
        String userId = "user-1";
        Todo todo = Objects.requireNonNull(todoService.createTodo(userId, "Todo").block());

        StepVerifier.create(todoService.completeTodo(userId, todo.id()))
            .assertNext(updatedTodo -> assertThat(updatedTodo.completedAt()).isNotNull())
            .verifyComplete();
    }

    @Test
    void testDeleteTodo() {
        String userId = "user-1";
        Todo todo = Objects.requireNonNull(todoService.createTodo(userId, "Todo").block());

        StepVerifier.create(todoService.deleteTodo(userId, todo.id()))
            .expectNext(true)
            .verifyComplete();

        StepVerifier.create(todoRepository.findById(todo.id()))
            .expectNextCount(0)
            .verifyComplete();
    }

    @Test
    void testCannotTouchOtherUsersTodo() {
        String userId1 = "user-1";
        String userId2 = "user-2";
        Todo todo = Objects.requireNonNull(todoService.createTodo(userId1, "Todo").block());

        StepVerifier.create(todoService.completeTodo(userId2, todo.id()))
            .expectNextCount(0)
            .verifyComplete();

        StepVerifier.create(todoService.deleteTodo(userId2, todo.id()))
            .expectNext(false)
            .verifyComplete();

        StepVerifier.create(todoRepository.findById(todo.id()))
            .expectNextCount(1)
            .verifyComplete();
    }
}
