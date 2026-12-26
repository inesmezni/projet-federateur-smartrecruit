FROM python:3.12-slim

WORKDIR /app
COPY requirements.txt .
# Index CPU de PyTorch : image bien plus légère que la version GPU
RUN pip install --no-cache-dir --timeout 60 --retries 10 -r requirements.txt --extra-index-url https://download.pytorch.org/whl/cpu

# Modèle inclus dans l'image : le conteneur démarre sans accès à Internet
ENV HF_HOME=/opt/modeles
RUN python -c "from sentence_transformers import SentenceTransformer; SentenceTransformer('paraphrase-multilingual-MiniLM-L12-v2')"
ENV HF_HUB_OFFLINE=1

COPY app ./app
RUN useradd --system smartrecruit
USER smartrecruit

EXPOSE 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
