FROM quay.io/keycloak/keycloak:26.7.1
COPY --chown=1000:0 ops/keycloak/themes/family-tree/ /opt/keycloak/themes/family-tree/
COPY --chown=1000:0 ops/railway/family-tree-realm.json /opt/keycloak/data/import/family-tree-realm.json
RUN /opt/keycloak/bin/kc.sh build --db=postgres
CMD ["start", "--optimized", "--import-realm"]
