-- FT-161: an account's email and display name follow Keycloak (decisions table, "User profile
-- and account settings"). They are taken from access tokens, and tokens of several sessions
-- are in use at once, so a token issued before an edit can arrive after one issued since.
-- profile_as_of is when the newest token whose details were taken was issued: an older one
-- never writes them back. Null (every account until its next request) takes any token's.
alter table account add column profile_as_of timestamptz;
