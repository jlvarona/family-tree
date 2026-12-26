import { bucket, defineRailway, github, image, ref, service, volume, type ServiceConfigInput } from 'railway/iac';
import { production } from './target.ts';

const source = github('jlvarona/family-tree', { branch: 'main', rootDirectory: '/' });
const deploy = { numReplicas: 1, restartPolicyType: 'ON_FAILURE', restartPolicyMaxRetries: 5 } as const;

function application(
  name: 'api' | 'auth' | 'web',
  config: Pick<ServiceConfigInput, 'env' | 'healthcheck' | 'healthcheckTimeout' | 'domains'>,
) {
  const dockerfilePath = `ops/railway/${name}.Dockerfile`;
  return service(name, {
    source, deploy, ...config,
    build: { builder: 'DOCKERFILE' as const, dockerfilePath },
    env: { PORT: '8080', RAILWAY_DOCKERFILE_PATH: dockerfilePath, ...config.env },
  });
}

function postgres(name: string) {
  const data = volume(`${name}-data`, { sizeMB: 500 });
  const db = service(name, {
    source: image('postgres:16'),
    deploy: { ...deploy, requiredMountPath: '/var/lib/postgresql/data' },
    volumeMounts: { '/var/lib/postgresql/data': data },
    env: {
      PGDATA: '/var/lib/postgresql/data/pgdata',
      POSTGRES_DB: 'family_tree',
      POSTGRES_USER: 'family_tree',
      POSTGRES_PASSWORD: { generator: '${{secret(48)}}' },
    },
  });
  return { data, db, url: `jdbc:postgresql://${name}.railway.internal:5432/family_tree` };
}

export function familyTree(target: typeof production) {
  return defineRailway((ctx, project) => {
    const uuid = /^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/;
    if (!uuid.test(target.projectId) || ctx.projectId !== target.projectId ||
        ctx.projectName !== 'family-tree' || ctx.environment !== 'production') {
      throw new Error('Check target.ts and railway status. Only the pinned family-tree production project is allowed.');
    }
    const { webOrigin, authOrigin } = target;
    if (webOrigin === authOrigin || ![webOrigin, authOrigin].every(url => /^https:\/\/[a-z0-9-]+(?:\.[a-z0-9-]+)+$/.test(url))) {
      throw new Error('Set two distinct HTTPS origins in target.ts without paths or trailing slashes.');
    }

    const appDb = postgres('app-db');
    const authDb = postgres('auth-db');
    // The CLI supports bucket policies ahead of the TypeScript SDK's BucketConfig.
    const policies = {
      corsRules: [{ origins: [webOrigin], methods: ['GET', 'PUT'], headers: ['Content-Type'], maxAgeSeconds: 600 }],
      expiryRules: [{ prefix: 'uploads/', days: 1 }],
    };
    const photos = bucket('photos', { region: 'sjc', ...policies });
    const issuer = `${authOrigin}/realms/family-tree`;
    const auth = application('auth', {
      env: {
        KC_DB: 'postgres', KC_DB_URL: authDb.url,
        KC_DB_USERNAME: authDb.db.env.POSTGRES_USER, KC_DB_PASSWORD: authDb.db.env.POSTGRES_PASSWORD,
        KC_HOSTNAME: authOrigin, KC_PROXY_HEADERS: 'xforwarded', KC_HTTP_ENABLED: 'true',
        KC_HTTP_PORT: '8080', WEB_ORIGIN: webOrigin,
        ...(target.bootstrapAdmin ? {
          KC_BOOTSTRAP_ADMIN_USERNAME: 'bootstrap',
          KC_BOOTSTRAP_ADMIN_PASSWORD: { generator: '${{secret(48)}}' },
        } : {}),
      },
    });
    const api = application('api', {
      healthcheck: '/health/live', healthcheckTimeout: 300,
      env: {
        DB_URL: appDb.url, DB_USER: appDb.db.env.POSTGRES_USER, DB_PASSWORD: appDb.db.env.POSTGRES_PASSWORD,
        OIDC_ISSUER: issuer, OIDC_AUDIENCE: 'family-tree-server',
        INVITATIONS_ENABLED: 'false', INVITATION_ACCEPT_URL: `${webOrigin}/`,
        MEDIA_S3_BUCKET: ref(photos, 'BUCKET'), MEDIA_S3_REGION: ref(photos, 'REGION'),
        MEDIA_S3_ENDPOINT: ref(photos, 'ENDPOINT'), MEDIA_S3_PATH_STYLE: 'false',
        MEDIA_S3_CREATE_BUCKET: 'false',
        AWS_ACCESS_KEY_ID: ref(photos, 'ACCESS_KEY_ID'), AWS_SECRET_ACCESS_KEY: ref(photos, 'SECRET_ACCESS_KEY'),
      },
    });
    const web = application('web', {
      healthcheck: '/', healthcheckTimeout: 60,
      env: { API_HOST: api.env.RAILWAY_PRIVATE_DOMAIN, OIDC_ISSUER: issuer },
    });

    return project('family-tree', {
      id: target.projectId, environments: ['production'],
      resources: [appDb.data, authDb.data, appDb.db, authDb.db, photos, auth, api, web],
    });
  });
}

export default familyTree(production);
