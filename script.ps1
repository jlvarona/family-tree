Set-Location 'E:\Development\Source\family-tree'

$kc = 'mappy-roadmap-keycloak-1'
$cli = '/opt/keycloak/bin/kcadm.sh'
$config = '/tmp/family-tree-recovery.config'

# Copy the login theme and prepared realm.
docker cp .\ops\keycloak\themes\family-tree "${kc}:/opt/keycloak/themes/family-tree"
if ($LASTEXITCODE -ne 0) { throw 'Theme copy failed' }

docker cp .\.gradle\family-tree-recovery-realm.json "${kc}:/tmp/family-tree-recovery-realm.json"
if ($LASTEXITCODE -ne 0) { throw 'Realm file copy failed' }

# Authenticate; enter the existing admin password when prompted.
docker exec -it $kc $cli config credentials --config $config --server http://localhost:8081 --realm master --user admin
if ($LASTEXITCODE -ne 0) { throw 'Administrator login failed' }

# Create only the missing family-tree realm.
docker exec $kc $cli create realms --config $config -f /tmp/family-tree-recovery-realm.json
if ($LASTEXITCODE -ne 0) { throw 'Realm import failed; stop here' }

# Verify the restored user and realm.
docker exec $kc $cli get users --config $config -r family-tree -q username=dev@example.com --fields 'id,username'

(Invoke-RestMethod 'http://localhost:8081/realms/family-tree/.well-known/openid-configuration').issuer