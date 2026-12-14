FROM python:3.12-slim
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PEGADOS_CORE_BIND=0.0.0.0 \
    PEGADOS_CORE_PORT=8787 \
    PEGADOS_CORE_DB=/data/core.db
WORKDIR /app
COPY server.py /app/server.py
COPY backup.py /app/backup.py
USER 10001:10001
EXPOSE 8787
CMD ["python", "/app/server.py"]
