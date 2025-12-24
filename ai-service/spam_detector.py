"""
Spam Detector Module
Implements Naive Bayes classifier with TF-IDF vectorization
"""

import re
import os
import joblib
import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.naive_bayes import MultinomialNB
from sklearn.model_selection import train_test_split, cross_val_score
from sklearn.metrics import accuracy_score, precision_score, recall_score, f1_score
from typing import Tuple, List, Dict

# Try to import NLTK, but don't fail if not available
try:
    import nltk
    from nltk.corpus import stopwords
    from nltk.tokenize import word_tokenize
    NLTK_AVAILABLE = True
    
    # Download required NLTK data
    try:
        nltk.data.find('tokenizers/punkt')
    except LookupError:
        nltk.download('punkt', quiet=True)
    
    try:
        nltk.data.find('corpora/stopwords')
    except LookupError:
        nltk.download('stopwords', quiet=True)
        
except ImportError:
    NLTK_AVAILABLE = False


class SpamDetector:
    """
    Spam detection using Naive Bayes classifier and TF-IDF vectorization
    """
    
    MODEL_PATH = "model.pkl"
    VECTORIZER_PATH = "tfidf.pkl"
    
    def __init__(self):
        self.vectorizer = None
        self.classifier = None
        self.metrics = {
            "accuracy": 0.0,
            "precision": 0.0,
            "recall": 0.0,
            "f1Score": 0.0,
            "totalTrainingSamples": 0
        }
        
        # Try to load existing model
        if os.path.exists(self.MODEL_PATH) and os.path.exists(self.VECTORIZER_PATH):
            self._load_model()
        else:
            # Train with default data if no model exists
            self.train_with_default_data()
    
    def _load_model(self):
        """Load saved model and vectorizer"""
        try:
            self.classifier = joblib.load(self.MODEL_PATH)
            self.vectorizer = joblib.load(self.VECTORIZER_PATH)
            print("Model loaded successfully")
        except Exception as e:
            print(f"Error loading model: {e}")
            self.train_with_default_data()
    
    def _save_model(self):
        """Save model and vectorizer to disk"""
        try:
            joblib.dump(self.classifier, self.MODEL_PATH)
            joblib.dump(self.vectorizer, self.VECTORIZER_PATH)
            print("Model saved successfully")
        except Exception as e:
            print(f"Error saving model: {e}")
    
    def preprocess_text(self, text: str) -> str:
        """
        Preprocess text for classification:
        - Convert to lowercase
        - Remove special characters
        - Remove stopwords (if NLTK available)
        - Remove extra whitespace
        """
        # Convert to lowercase
        text = text.lower()
        
        # Remove URLs
        text = re.sub(r'http\S+|www\S+', '', text)
        
        # Remove email addresses
        text = re.sub(r'\S+@\S+', '', text)
        
        # Remove special characters and numbers
        text = re.sub(r'[^a-zA-Z\s]', '', text)
        
        # Tokenize and remove stopwords if NLTK is available
        if NLTK_AVAILABLE:
            try:
                stop_words = set(stopwords.words('english'))
                tokens = word_tokenize(text)
                tokens = [token for token in tokens if token not in stop_words and len(token) > 2]
                text = ' '.join(tokens)
            except Exception:
                pass
        
        # Remove extra whitespace
        text = ' '.join(text.split())
        
        return text
    
    def train(self, texts: List[str], labels: List[int]) -> float:
        """
        Train the spam classifier
        
        Args:
            texts: List of email texts
            labels: List of labels (0=ham, 1=spam)
        
        Returns:
            Accuracy score on validation set
        """
        # Preprocess texts
        processed_texts = [self.preprocess_text(text) for text in texts]
        
        # Split data
        X_train, X_test, y_train, y_test = train_test_split(
            processed_texts, labels, test_size=0.2, random_state=42
        )
        
        # Create TF-IDF vectorizer
        self.vectorizer = TfidfVectorizer(
            max_features=5000,
            ngram_range=(1, 2),
            min_df=2,
            max_df=0.95
        )
        
        # Fit and transform training data
        X_train_tfidf = self.vectorizer.fit_transform(X_train)
        X_test_tfidf = self.vectorizer.transform(X_test)
        
        # Train Naive Bayes classifier
        self.classifier = MultinomialNB(alpha=0.1)
        self.classifier.fit(X_train_tfidf, y_train)
        
        # Evaluate
        y_pred = self.classifier.predict(X_test_tfidf)
        
        self.metrics = {
            "accuracy": float(accuracy_score(y_test, y_pred)),
            "precision": float(precision_score(y_test, y_pred, zero_division=0)),
            "recall": float(recall_score(y_test, y_pred, zero_division=0)),
            "f1Score": float(f1_score(y_test, y_pred, zero_division=0)),
            "totalTrainingSamples": len(texts)
        }
        
        # Save model
        self._save_model()
        
        return self.metrics["accuracy"]
    
    def train_with_default_data(self):
        """Train model with built-in sample data"""
        # Sample spam emails
        spam_samples = [
            "Congratulations! You have won $1,000,000! Click here to claim your prize now!",
            "FREE VIAGRA! Buy now and get 50% off! Limited time offer!",
            "You are selected for a free iPhone! Click the link to claim your reward!",
            "Make money fast! Work from home and earn $5000 per week!",
            "URGENT: Your bank account has been compromised. Click here to verify!",
            "Winner! You have been selected for our lottery. Claim your $500,000 prize!",
            "Hot singles in your area! Click to meet them now!",
            "Get rich quick! Investment opportunity with guaranteed returns!",
            "Free casino bonus! Double your money today!",
            "Nigerian prince needs your help. $10 million reward!",
            "Act now! Limited time discount on all products! 90% OFF!",
            "You've been pre-approved for a credit card with $50,000 limit!",
            "Lose weight fast! Magic pills that work overnight!",
            "Cheap medications online! No prescription needed!",
            "Your computer is infected! Download our antivirus now!",
            "Exclusive offer just for you! Don't miss out!",
            "Wire transfer needed urgently! Help me move funds!",
            "Free gift card! Complete survey to claim!",
            "Bitcoin investment opportunity! 1000% returns guaranteed!",
            "You're a winner! Call now to claim your prize!",
            "Congratulations winner! You have been selected!",
            "Free money! No strings attached!",
            "Limited time! Buy one get three free!",
            "Make money online! Easy steps to become rich!",
            "Your inheritance awaits! Contact lawyer immediately!",
        ]
        
        # Sample ham (non-spam) emails
        ham_samples = [
            "Hi John, can we meet for lunch tomorrow at noon?",
            "Please find attached the quarterly report for your review.",
            "Thanks for your email. I'll get back to you by end of day.",
            "The meeting has been rescheduled to 3 PM on Friday.",
            "Happy birthday! Wishing you a wonderful day!",
            "Here's the project update you requested.",
            "Can you please review the attached document?",
            "I'll be out of office next week for vacation.",
            "Thank you for your purchase. Your order is confirmed.",
            "Reminder: Team meeting at 10 AM tomorrow.",
            "Please let me know if you have any questions.",
            "I hope this email finds you well.",
            "Looking forward to our discussion next week.",
            "Here are the notes from today's meeting.",
            "Could you please send me the updated schedule?",
            "Great job on the presentation yesterday!",
            "I've completed the task you assigned.",
            "Let me know when you're available to call.",
            "Thanks for the quick response!",
            "The deadline has been extended to next Friday.",
            "Please confirm your attendance for the event.",
            "I'll review the proposal and get back to you.",
            "Here's the link to the shared document.",
            "Can we schedule a call for tomorrow?",
            "Thank you for your continued support.",
        ]
        
        # Combine data
        texts = spam_samples + ham_samples
        labels = [1] * len(spam_samples) + [0] * len(ham_samples)
        
        # Train
        self.train(texts, labels)
        print(f"Model trained with {len(texts)} samples")
    
    def predict(self, text: str) -> Tuple[bool, float, float]:
        """
        Predict if text is spam
        
        Args:
            text: Email text to classify
        
        Returns:
            Tuple of (is_spam, spam_score, confidence)
        """
        if self.vectorizer is None or self.classifier is None:
            # Fallback to keyword-based detection
            return self._keyword_fallback(text)
        
        try:
            # Preprocess
            processed_text = self.preprocess_text(text)
            
            # Vectorize
            text_tfidf = self.vectorizer.transform([processed_text])
            
            # Predict
            prediction = self.classifier.predict(text_tfidf)[0]
            probabilities = self.classifier.predict_proba(text_tfidf)[0]
            
            spam_probability = probabilities[1] if len(probabilities) > 1 else probabilities[0]
            confidence = max(probabilities)
            
            return bool(prediction == 1), float(spam_probability), float(confidence)
        except Exception as e:
            print(f"Prediction error: {e}")
            return self._keyword_fallback(text)
    
    def _keyword_fallback(self, text: str) -> Tuple[bool, float, float]:
        """Fallback keyword-based spam detection"""
        text_lower = text.lower()
        
        spam_keywords = [
            "free", "winner", "congratulations", "click here", "urgent",
            "limited time", "act now", "million dollars", "lottery",
            "prize", "viagra", "casino", "gambling", "cheap", "discount"
        ]
        
        spam_count = sum(1 for keyword in spam_keywords if keyword in text_lower)
        spam_score = min(spam_count * 0.15, 1.0)
        is_spam = spam_score >= 0.5
        
        return is_spam, spam_score, 0.6  # Lower confidence for fallback
    
    def is_model_loaded(self) -> bool:
        """Check if model is loaded"""
        return self.classifier is not None and self.vectorizer is not None
    
    def get_metrics(self) -> Dict:
        """Get model metrics"""
        return self.metrics


if __name__ == "__main__":
    # Test the detector
    detector = SpamDetector()
    
    test_emails = [
        "Hi, can we meet for lunch tomorrow?",
        "Congratulations! You have won $1,000,000! Click here now!",
        "Please find the attached report for your review.",
        "FREE VIAGRA! Limited time offer! Act now!",
    ]
    
    for email in test_emails:
        is_spam, score, conf = detector.predict(email)
        print(f"\nEmail: {email[:50]}...")
        print(f"Is Spam: {is_spam}, Score: {score:.2f}, Confidence: {conf:.2f}")
