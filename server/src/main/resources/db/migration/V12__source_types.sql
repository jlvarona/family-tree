-- FT-062: source types (user decision, decisions table "Source types (FT-062)").
--
-- The seven V1 types stay as they are; notarial, military, immigration and cemetery
-- records are added. V1 declared the check inline, so PostgreSQL named it
-- source_type_check; it is replaced by a named constraint listing every SourceType.
-- Existing rows keep their values, which are all still allowed.

alter table source drop constraint source_type_check;

alter table source add constraint source_type_check check (type in (
    'VITAL_RECORD', 'CENSUS', 'CHURCH_RECORD', 'NEWSPAPER',
    'FAMILY_BIBLE', 'ORAL_HISTORY',
    'NOTARIAL_RECORD', 'MILITARY_RECORD', 'IMMIGRATION_RECORD', 'CEMETERY_RECORD',
    'OTHER'
));
