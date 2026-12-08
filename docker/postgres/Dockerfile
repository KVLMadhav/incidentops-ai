# PostgreSQL 17 on Alpine (same base as before, so existing data volumes stay compatible) plus the pgvector extension.
FROM postgres:17-alpine AS build
ARG PGVECTOR_VERSION=0.8.0
RUN apk add --no-cache build-base wget tar \
 && wget -qO /tmp/pgvector.tar.gz "https://github.com/pgvector/pgvector/archive/refs/tags/v${PGVECTOR_VERSION}.tar.gz" \
 && mkdir /tmp/pgvector && tar -xzf /tmp/pgvector.tar.gz -C /tmp/pgvector --strip-components=1 \
 && cd /tmp/pgvector && make OPTFLAGS="" with_llvm=no && make install with_llvm=no
FROM postgres:17-alpine
COPY --from=build /usr/local/lib/postgresql/vector.so /usr/local/lib/postgresql/
COPY --from=build /usr/local/share/postgresql/extension/vector* /usr/local/share/postgresql/extension/
