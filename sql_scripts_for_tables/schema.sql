CREATE TABLE IF NOT EXISTS users
(
    id
    BIGINT
    GENERATED
    ALWAYS AS
    IDENTITY
    PRIMARY
    KEY,
    first_name
    VARCHAR
(
    50
) NOT NULL,
    last_name VARCHAR
(
    50
) NOT NULL
    );

CREATE TABLE IF NOT EXISTS friendships
(
    id1
    BIGINT
    REFERENCES
    users
(
    id
) ON DELETE CASCADE,
    id2 BIGINT REFERENCES users
(
    id
) ON DELETE CASCADE,
    PRIMARY KEY
(
    id1,
    id2
),
    CHECK
(
    id1 <
    id2
)
    );

CREATE TABLE friend_requests
(
    id      INT PRIMARY KEY,
    from_ID INT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    to_ID   INT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status  VARCHAR(20) NOT NULL
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    date    TIMESTAMP   NOT NULL,
    CHECK (from_ID <> to_ID)
);

CREATE SEQUENCE IF NOT EXISTS friend_requests_id_seq;

SELECT setval(
               'friend_requests_id_seq',
               GREATEST(COALESCE((SELECT MAX(id) FROM friend_requests), 0) + 1, 1),
               false
       );

ALTER TABLE friend_requests
    ALTER COLUMN id SET DEFAULT nextval('friend_requests_id_seq');

ALTER SEQUENCE friend_requests_id_seq
    OWNED BY friend_requests.id;

ALTER TABLE public.users
    ADD COLUMN username VARCHAR(30),
    ADD COLUMN password VARCHAR(50);

ALTER TABLE public.users
    ADD CONSTRAINT users_username_unique UNIQUE (username) ,
ALTER
COLUMN username NOT NULL,
    ALTER
COLUMN password NOT NULL;

CREATE TABLE messages
(
    id       BIGSERIAL PRIMARY KEY,
    from_id  BIGINT    NOT NULL REFERENCES users (id),
    text     TEXT      NOT NULL,
    date     TIMESTAMP NOT NULL,
    reply_to BIGINT    REFERENCES messages (id) ON DELETE SET NULL
);

CREATE TABLE message_recipients
(
    message_id BIGINT NOT NULL REFERENCES messages (id) ON DELETE CASCADE,
    to_id      BIGINT NOT NULL REFERENCES users (id),
    PRIMARY KEY (message_id, to_id)
);

