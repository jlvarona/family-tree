import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
import { createRailwayContext, project } from 'railway/iac';
import definition, { familyTree } from './railway.ts';
import { production } from './target.ts';

test('PowerShell finds the global npm binary once and rejects a launcher-only install',
  { skip: process.platform !== 'win32' }, (t) => {
    const prefix = mkdtempSync(join(tmpdir(), 'family tree cli '));
    t.after(() => rmSync(prefix, { recursive: true, force: true }));
    const bin = join(prefix, 'node_modules', '@railway', 'cli', 'bin');
    mkdirSync(bin, { recursive: true });
    writeFileSync(join(prefix, 'railway.cmd'), '@echo railway 5.91.2');
    const run = () => execFileSync('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', `
      $ErrorActionPreference = 'Stop'
      $env:Path = ($env:Path -split ';' | Where-Object { $_ -and !(Test-Path -LiteralPath "$_\\railway.exe") }) -join ';'
      $env:Path = "$env:npm_config_prefix;$env:Path"
      & ./prepare-cli.ps1
      $first = $env:Path
      & ./prepare-cli.ps1
      if ($first -ne $env:Path) { throw 'PATH changed twice' }
      (Get-Command railway.exe -CommandType Application).Source
    `], { cwd: new URL('.', import.meta.url), env: { ...process.env, npm_config_prefix: prefix },
      encoding: 'utf8', stdio: 'pipe' }).trim();

    assert.throws(run, /railway\.exe not found/);
    const native = join(bin, 'railway.exe');
    writeFileSync(native, ''); // Discoverability only. Never execute the fixture.
    assert.equal(run(), native);
  });

const target = {
  projectId: '11111111-2222-3333-4444-555555555555',
  webOrigin: 'https://web.example.org',
  authOrigin: 'https://auth.example.org',
  bootstrapAdmin: true,
};
const context = { projectId: target.projectId, projectName: 'family-tree', environment: 'production' };

async function resources(settings = target, linked = context) {
  const plan = await familyTree(settings)(createRailwayContext(linked), project);
  assert.equal(plan.id, target.projectId);
  const nodes = plan.resources!.flat();
  const services = nodes.filter(node => node.type === 'service');
  return { nodes, services: Object.fromEntries(services.map(node => [node.name, node])) };
}

test('the checked-in target is either entirely unconfigured or usable for production', async () => {
  const linked = createRailwayContext({ ...context, projectId: production.projectId });
  if (!production.projectId && !production.webOrigin && !production.authOrigin) {
    await assert.rejects(async () => definition(linked, project), /pinned/);
    return;
  }
  const configured = await definition(linked, project);
  assert.equal(configured.id, production.projectId);
});

test('rejects missing pins, other projects, other environments and unsafe origins', async () => {
  for (const change of [{ projectId: '' }, { projectName: 'capable-essence' }, { environment: 'staging' }]) {
    await assert.rejects(resources(target, { ...context, ...change }), /pinned/);
  }
  await assert.rejects(resources({ ...target, projectId: '' }), /pinned/);
  for (const webOrigin of ['', 'http://web.example.org', target.authOrigin, 'https://web.example.org/']) {
    await assert.rejects(resources({ ...target, webOrigin }), /HTTPS/);
  }
});

test('deploys three distinct images from main and keeps the issuer and private API consistent', async () => {
  const { services } = await resources();
  for (const name of ['api', 'auth', 'web']) {
    const app = services[name];
    assert.equal(app.source?.repo, 'jlvarona/family-tree');
    assert.equal(app.source?.branch, 'main');
    const path = `ops/railway/${name}.Dockerfile`;
    assert.equal(app.build?.dockerfilePath, path);
    assert.deepEqual(app.variables?.RAILWAY_DOCKERFILE_PATH, { type: 'literal', value: path });
    assert.match(readFileSync(new URL('../' + path, import.meta.url), 'utf8'), /^FROM /);
  }
  const { api, web, auth } = services;
  assert.equal(api.deploy?.healthcheckPath, '/health/live');
  assert.deepEqual(web.variables?.API_HOST, { type: 'reference', resource: 'service.api', output: 'RAILWAY_PRIVATE_DOMAIN' });
  assert.deepEqual(web.variables?.OIDC_ISSUER, api.variables?.OIDC_ISSUER);
  assert.deepEqual(api.variables?.OIDC_ISSUER, { type: 'literal', value: target.authOrigin + '/realms/family-tree' });
  assert.deepEqual(auth.variables?.WEB_ORIGIN, { type: 'literal', value: target.webOrigin });
  assert.ok(auth.variables?.KC_BOOTSTRAP_ADMIN_PASSWORD);
  const locked = await resources({ ...target, bootstrapAdmin: false });
  assert.equal(locked.services.auth.variables?.KC_BOOTSTRAP_ADMIN_PASSWORD, undefined);
});

test('isolates persistent data and grants photo access only to the API', async () => {
  const { nodes, services } = await resources();
  assert.equal(nodes.length, 8);
  for (const [name, db, variable] of [['api', 'app-db', 'DB_PASSWORD'], ['auth', 'auth-db', 'KC_DB_PASSWORD']]) {
    assert.equal(services[db].volumeAttachments?.[db + '-data'].mountPath, '/var/lib/postgresql/data');
    assert.equal(services[db].networking?.tcpProxies, undefined);
    assert.deepEqual(services[name].variables?.[variable], {
      type: 'reference', resource: 'service.' + db, output: 'POSTGRES_PASSWORD',
    });
  }
  assert.deepEqual(services.api.variables?.AWS_SECRET_ACCESS_KEY, {
    type: 'reference', resource: 'bucket.photos', output: 'SECRET_ACCESS_KEY',
  });
  assert.deepEqual(Object.keys(services.web.variables!).sort(), ['API_HOST', 'OIDC_ISSUER', 'PORT', 'RAILWAY_DOCKERFILE_PATH']);
  const photos = nodes.find(node => node.type === 'bucket');
  assert.deepEqual(photos?.config, {
    region: 'sjc',
    corsRules: [{ origins: [target.webOrigin], methods: ['GET', 'PUT'], headers: ['Content-Type'], maxAgeSeconds: 600 }],
    expiryRules: [{ prefix: 'uploads/', days: 1 }],
  });
});

test('imports a production realm without development users, password grants or wildcard redirects', () => {
  const realm = JSON.parse(readFileSync(new URL('../ops/railway/family-tree-realm.json', import.meta.url), 'utf8'));
  assert.equal(realm.users, undefined);
  assert.equal(realm.sslRequired, 'all');
  assert.equal(realm.registrationAllowed, false);
  const client = realm.clients.find((item: { clientId: string }) => item.clientId === 'family-tree-web');
  assert.deepEqual(client.redirectUris, ['${WEB_ORIGIN}/']);
  assert.deepEqual(client.webOrigins, ['${WEB_ORIGIN}']);
  assert.equal(client.directAccessGrantsEnabled, false);
  assert.equal(client.attributes['pkce.code.challenge.method'], 'S256');
  assert.equal(client.protocolMappers[0].config['included.client.audience'], 'family-tree-server');
});
