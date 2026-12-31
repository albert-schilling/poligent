-- The kinds of facts a Profile can hold. The app compares them with Profile.kt at startup.
create table profile_attributes (
    id uuid primary key default uuidv7(),

    name text not null unique,
    category text not null check (category in ('BASE', 'WORK', 'EDUCATION', 'FAMILY')),
    type text not null check (type in ('ENUM', 'ENUM_SET', 'BOOLEAN', 'NUMBER')),
    -- This attribute only makes sense once the Profile has a value for that one.
    depends_on_id uuid references profile_attributes
);

insert into profile_attributes (name, category, type) values
    ('birth_year', 'BASE', 'NUMBER'),
    ('retired', 'BASE', 'BOOLEAN'),
    ('employment', 'WORK', 'ENUM_SET'),
    ('job_seeking', 'WORK', 'BOOLEAN'),
    ('working_time', 'WORK', 'ENUM'),
    ('fixed_term', 'WORK', 'BOOLEAN'),
    ('shift_work', 'WORK', 'BOOLEAN'),
    ('company_size', 'WORK', 'NUMBER'),
    ('education', 'EDUCATION', 'ENUM'),
    ('parent', 'FAMILY', 'BOOLEAN'),
    ('caring_for_relatives', 'FAMILY', 'BOOLEAN');

update profile_attributes
set depends_on_id = (select id from profile_attributes where name = 'employment')
where name in ('working_time', 'fixed_term', 'shift_work', 'company_size');

create table affected_groups (
    id uuid primary key default uuidv7(),
    -- The group's Criteria, sorted and joined, so each set exists once.
    criteria_key text not null unique
);

create table affected_group_criteria (
    affected_group_id uuid not null references affected_groups on delete cascade,
    profile_attribute_id uuid not null references profile_attributes,
    -- Compares the age derived from the attribute, which is then birth_year, instead of its value.
    is_age boolean not null,
    operator text not null check (
        operator in ('EQ', 'NEQ', 'CONTAINS', 'NOT_CONTAINS', 'GT', 'GTE', 'LT', 'LTE')
    ),
    value text not null,

    primary key (affected_group_id, profile_attribute_id, is_age, operator, value)
);

create table procedure_effects (
    id uuid primary key default uuidv7(),

    procedure_id uuid not null references procedures on delete cascade,
    printed_paper_id uuid not null references printed_papers on delete cascade,
    affected_group_id uuid not null references affected_groups,

    addressee_quote text not null,
    effect text not null,
    impact_level text not null check (impact_level in ('HIGH', 'MEDIUM', 'LOW')),
    is_fully_mapped boolean not null,
    cited_passage text not null,

    model text not null,
    prompt_version text not null,
    attributes_version text not null
);

-- An extraction replaces a Printed paper's Effects, then deletes the groups no Effect points to.
create index on procedure_effects (printed_paper_id);
create index on procedure_effects (affected_group_id);
