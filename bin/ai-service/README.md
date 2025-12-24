# AI Spam Detection Service

A FastAPI-based microservice for spam email detection using Naive Bayes classifier and TF-IDF vectorization.

## Requirements

- Python 3.9+
- FastAPI
- scikit-learn
- NLTK
- uvicorn

## Installation

```bash
cd ai-service
pip install -r requirements.txt
python -m nltk.downloader punkt stopwords
```

## Running

```bash
uvicorn main:app --reload --port 8000
```

## API Endpoints

- `POST /api/spam/check` - Check if email is spam
- `POST /api/spam/train` - Train model with new data
- `GET /api/spam/metrics` - Get model performance metrics
- `GET /health` - Health check

## Training Data

The model is trained on a combination of:
- SpamAssassin public corpus
- Custom generated examples

## Model Details

- Algorithm: Multinomial Naive Bayes
- Vectorization: TF-IDF with n-grams (1,2)
- Features: Subject + Body text
