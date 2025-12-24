"""
AI Spam Detection & Sentiment Analysis Service
FastAPI application for detecting spam emails and analyzing sentiment
"""

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from typing import Optional, List
import joblib
import os
import numpy as np

from spam_detector import SpamDetector
from sentiment_analyzer import SentimentAnalyzer

# Initialize FastAPI app
app = FastAPI(
    title="Email AI Service API",
    description="AI-powered spam detection and sentiment analysis service",
    version="2.0.0"
)

# CORS configuration
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:5173", "http://localhost:8080", "http://localhost:3000", "http://localhost"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Initialize detectors
detector = SpamDetector()
sentiment_analyzer = SentimentAnalyzer()

# Request/Response models
class SpamCheckRequest(BaseModel):
    subject: str
    body: str

class SpamCheckResponse(BaseModel):
    isSpam: bool
    spamScore: float
    confidence: float

class SentimentRequest(BaseModel):
    subject: str
    body: str

class SentimentResponse(BaseModel):
    sentiment: str  # POSITIVE, NEGATIVE, NEUTRAL
    score: float    # -1.0 to 1.0
    confidence: float
    positiveWords: List[str]
    negativeWords: List[str]
    emoji: str

class FullAnalysisRequest(BaseModel):
    subject: str
    body: str

class FullAnalysisResponse(BaseModel):
    # Spam analysis
    isSpam: bool
    spamScore: float
    spamConfidence: float
    # Sentiment analysis
    sentiment: str
    sentimentScore: float
    sentimentConfidence: float
    sentimentEmoji: str

class TrainRequest(BaseModel):
    data: list[dict]  # List of {"text": "...", "label": 0/1}

class TrainResponse(BaseModel):
    message: str
    samplesProcessed: int
    accuracy: float

class MetricsResponse(BaseModel):
    accuracy: float
    precision: float
    recall: float
    f1Score: float
    totalTrainingSamples: int


@app.get("/health")
async def health_check():
    """Health check endpoint"""
    return {
        "status": "healthy", 
        "model_loaded": detector.is_model_loaded(),
        "services": ["spam_detection", "sentiment_analysis"]
    }


@app.post("/api/spam/check", response_model=SpamCheckResponse)
async def check_spam(request: SpamCheckRequest):
    """
    Check if an email is spam
    
    - **subject**: Email subject line
    - **body**: Email body content
    
    Returns spam classification with confidence score
    """
    try:
        # Combine subject and body for analysis
        text = f"{request.subject} {request.body}"
        
        # Get prediction
        is_spam, spam_score, confidence = detector.predict(text)
        
        return SpamCheckResponse(
            isSpam=is_spam,
            spamScore=spam_score,
            confidence=confidence
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Prediction error: {str(e)}")


@app.post("/api/sentiment/analyze", response_model=SentimentResponse)
async def analyze_sentiment(request: SentimentRequest):
    """
    Analyze email sentiment
    
    - **subject**: Email subject line
    - **body**: Email body content
    
    Returns sentiment classification (POSITIVE, NEGATIVE, NEUTRAL)
    """
    try:
        # Combine subject and body for analysis
        text = f"{request.subject} {request.body}"
        
        # Get sentiment
        sentiment, score, details = sentiment_analyzer.analyze(text)
        emoji = sentiment_analyzer.get_emoji(sentiment)
        
        return SentimentResponse(
            sentiment=sentiment,
            score=score,
            confidence=details["confidence"],
            positiveWords=details["positiveWords"],
            negativeWords=details["negativeWords"],
            emoji=emoji
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Sentiment analysis error: {str(e)}")


@app.post("/api/analyze/full", response_model=FullAnalysisResponse)
async def full_analysis(request: FullAnalysisRequest):
    """
    Perform full email analysis including spam detection and sentiment analysis
    
    - **subject**: Email subject line
    - **body**: Email body content
    
    Returns both spam and sentiment analysis results
    """
    try:
        text = f"{request.subject} {request.body}"
        
        # Spam analysis
        is_spam, spam_score, spam_confidence = detector.predict(text)
        
        # Sentiment analysis
        sentiment, sentiment_score, sentiment_details = sentiment_analyzer.analyze(text)
        emoji = sentiment_analyzer.get_emoji(sentiment)
        
        return FullAnalysisResponse(
            isSpam=is_spam,
            spamScore=spam_score,
            spamConfidence=spam_confidence,
            sentiment=sentiment,
            sentimentScore=sentiment_score,
            sentimentConfidence=sentiment_details["confidence"],
            sentimentEmoji=emoji
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Analysis error: {str(e)}")


@app.post("/api/spam/train", response_model=TrainResponse)
async def train_model(request: TrainRequest):
    """
    Train/retrain the spam detection model with new data
    
    - **data**: List of training samples with text and label (0=ham, 1=spam)
    """
    try:
        if len(request.data) < 10:
            raise HTTPException(status_code=400, detail="Need at least 10 samples for training")
        
        texts = [item.get("text", "") for item in request.data]
        labels = [item.get("label", 0) for item in request.data]
        
        accuracy = detector.train(texts, labels)
        
        return TrainResponse(
            message="Model trained successfully",
            samplesProcessed=len(texts),
            accuracy=accuracy
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Training error: {str(e)}")


@app.get("/api/spam/metrics", response_model=MetricsResponse)
async def get_metrics():
    """Get current model performance metrics"""
    try:
        metrics = detector.get_metrics()
        return MetricsResponse(**metrics)
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Error getting metrics: {str(e)}")


@app.post("/api/spam/retrain")
async def retrain_with_default_data():
    """Retrain model with default training data"""
    try:
        detector.train_with_default_data()
        return {"message": "Model retrained with default data", "success": True}
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Retraining error: {str(e)}")


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
