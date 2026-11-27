FROM python:3.13-slim
WORKDIR /app

COPY requirements.txt .
# gunicorn is the production web server; Flask's built-in one is only for development
RUN pip install --no-cache-dir -r requirements.txt gunicorn==23.0.0

COPY app.py features.py ./
COPY model ./model

EXPOSE 5000
# PORT and WEB_CONCURRENCY let hosting platforms choose the port and the number of
# worker processes (the free demo host has 512 MB, enough for one worker).
CMD ["sh", "-c", "exec gunicorn --bind 0.0.0.0:${PORT:-5000} --workers ${WEB_CONCURRENCY:-2} app:app"]
