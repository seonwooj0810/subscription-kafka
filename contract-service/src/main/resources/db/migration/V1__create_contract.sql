CREATE TABLE contract (
	id                      uuid PRIMARY KEY,
	member_id               uuid         NOT NULL,
	contractor_phone_number varchar(20)  NOT NULL,
	plan_name               varchar(100) NOT NULL,
	amount                  bigint       NOT NULL,
	status                  varchar(20)  NOT NULL,
	created_at              timestamptz  NOT NULL
);

CREATE INDEX contract_member_id_idx ON contract (member_id);

CREATE TABLE phone_number_history (
	id           uuid PRIMARY KEY,
	contract_id  uuid        NOT NULL REFERENCES contract (id),
	phone_number varchar(20) NOT NULL,
	created_at   timestamptz NOT NULL
);

CREATE INDEX phone_number_history_contract_id_idx ON phone_number_history (contract_id);

CREATE TABLE outbox_event (
	id           uuid PRIMARY KEY,
	type         varchar(30) NOT NULL,
	contract_id  uuid        NOT NULL,
	member_id    uuid        NOT NULL,
	phone_number varchar(20) NOT NULL,
	amount       bigint      NOT NULL,
	status       varchar(20) NOT NULL,
	retry_count  int         NOT NULL,
	created_at   timestamptz NOT NULL,
	processed_at timestamptz
);

CREATE INDEX outbox_event_pending_idx ON outbox_event (created_at) WHERE status = 'PENDING';
