-- Let the database enforce the title rule that TodoTitle enforces in the app:
-- not blank, and at most 500 characters. The check is a backstop, so it is
-- slightly looser than the app: it counts code points (the app counts UTF-16
-- units) and only treats ASCII whitespace as blank. It never rejects a title
-- the app accepts.

-- First bring rows saved before the rule existed inside it.
UPDATE app.todos
SET title = left(title, 500)
WHERE char_length(title) > 500;

UPDATE app.todos
SET title = 'Untitled'
WHERE btrim(title, E' \t\n\x0B\f\r') = '';

ALTER TABLE app.todos
    ADD CONSTRAINT todos_title_check
    CHECK (btrim(title, E' \t\n\x0B\f\r') <> '' AND char_length(title) <= 500);
