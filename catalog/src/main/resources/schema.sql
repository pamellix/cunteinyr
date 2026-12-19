CREATE TABLE IF NOT EXISTS authors (
    id BIGINT PRIMARY KEY,
    name TEXT UNIQUE NOT NULL
);
CREATE TABLE IF NOT EXISTS books (
    id BIGINT PRIMARY KEY,
    title TEXT NOT NULL,
    author_id BIGINT NOT NULL REFERENCES authors(id),
    genre TEXT NOT NULL,
    favorites INTEGER NOT NULL DEFAULT 0
);
INSERT INTO authors VALUES (1,'Михаил Булгаков'), (2,'Фёдор Достоевский'),
    (3,'Аркадий и Борис Стругацкие'), (4,'Станислав Лем'),
    (5,'Агата Кристи'), (6,'Артур Конан Дойл') ON CONFLICT DO NOTHING;
INSERT INTO books (id,title,author_id,genre) VALUES
    (1,'Мастер и Маргарита',1,'Роман'), (2,'Идиот',2,'Роман'),
    (3,'Пикник на обочине',3,'Фантастика'), (4,'Солярис',4,'Фантастика'),
    (5,'Убийство в Восточном экспрессе',5,'Детектив'), (6,'Собака Баскервилей',6,'Детектив')
ON CONFLICT DO NOTHING;
