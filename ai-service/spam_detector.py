"""
Spam Detector Module
Implements Naive Bayes classifier with TF-IDF vectorization
Enhanced with keyword-based boost for better accuracy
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
    Enhanced with keyword-based boost for better accuracy
    """
    
    MODEL_PATH = "model.pkl"
    VECTORIZER_PATH = "tfidf.pkl"
    
    # High-confidence spam keywords with boost weights
    SPAM_KEYWORDS = {
        # Lottery/Prize scams
        "congratulation": 0.25,
        "congratulations": 0.25,
        "you won": 0.30,
        "you have won": 0.30,
        "winner": 0.20,
        "lottery": 0.25,
        "prize": 0.15,
        "jackpot": 0.25,
        "million dollar": 0.25,
        "1000000": 0.20,
        "1,000,000": 0.20,
        "1.000.000": 0.20,
        
        # Urgency/Action
        "click here": 0.20,
        "click now": 0.20,
        "act now": 0.20,
        "limited time": 0.15,
        "urgent": 0.15,
        "hurry": 0.10,
        "expires": 0.10,
        "don't miss": 0.10,
        "last chance": 0.15,
        
        # Money/Financial
        "free money": 0.25,
        "make money": 0.15,
        "earn money": 0.10,
        "get rich": 0.20,
        "100% free": 0.20,
        "no cost": 0.10,
        "cash bonus": 0.15,
        "credit card": 0.08,
        "wire transfer": 0.20,
        "bank account": 0.08,
        
        # Phishing
        "verify your account": 0.20,
        "confirm your identity": 0.20,
        "suspended": 0.15,
        "unauthorized": 0.15,
        "security alert": 0.10,
        "password reset": 0.08,
        
        # Products/Sales
        "viagra": 0.30,
        "cheap meds": 0.25,
        "weight loss": 0.15,
        "lose weight": 0.15,
        "no prescription": 0.25,
        "discount": 0.05,
        "50% off": 0.10,
        "90% off": 0.15,
        "best price": 0.08,
        
        # Nigerian scams
        "nigerian": 0.20,
        "inheritance": 0.15,
        "beneficiary": 0.15,
        "next of kin": 0.20,
        
        # Crypto scams
        "bitcoin": 0.08,
        "crypto": 0.05,
        "guaranteed returns": 0.20,
        "investment opportunity": 0.15,
        
        # Dating scams
        "singles in your area": 0.25,
        "hot singles": 0.25,
        "meet now": 0.15,
        
        # Casino/Gambling
        "casino": 0.20,
        "gambling": 0.15,
        "bet now": 0.15,
        "free spins": 0.20,
    }
    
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
    
    def _calculate_keyword_boost(self, text: str) -> float:
        """
        Calculate spam score boost based on keyword matching
        Returns a value between 0 and 1
        """
        text_lower = text.lower()
        total_boost = 0.0
        matched_keywords = []
        
        for keyword, weight in self.SPAM_KEYWORDS.items():
            if keyword in text_lower:
                total_boost += weight
                matched_keywords.append(keyword)
        
        # Cap the boost at 0.8 to leave room for ML model
        boost = min(total_boost, 0.8)
        
        if matched_keywords:
            print(f"Spam keywords detected: {matched_keywords}, boost: {boost:.2f}")
        
        return boost
    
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
            min_df=1,  # Changed from 2 to 1 for smaller datasets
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
        """Train model with expanded built-in sample data"""
        # Expanded spam samples (50+ samples)
        spam_samples = [
            # Lottery/Prize scams
            "Congratulations! You have won $1,000,000! Click here to claim your prize now!",
            "You are the lucky winner of our $500,000 lottery! Claim now!",
            "Winner! You have been selected for our lottery. Claim your $500,000 prize!",
            "Congratulation! You won 1.000.000$ Click here to get it now!",
            "You've won the grand prize! $2,000,000 waiting for you!",
            "WINNER NOTIFICATION: You have won £1,500,000.00",
            "Your email won $1 million in our online lottery!",
            "Jackpot winner! Claim your $750,000 prize today!",
            
            # Viagra/Pharmacy spam
            "FREE VIAGRA! Buy now and get 50% off! Limited time offer!",
            "Cheap medications online! No prescription needed!",
            "Get Viagra for only $1 per pill! Order now!",
            "Pharmacy discount: 90% off all medications!",
            "Weight loss pills that actually work! Lose 30 lbs in 30 days!",
            "Lose weight fast! Magic pills that work overnight!",
            
            # Product offers
            "You are selected for a free iPhone! Click the link to claim your reward!",
            "Free gift card! Complete survey to claim!",
            "Get your FREE Samsung Galaxy now! Limited offer!",
            "Exclusive offer just for you! Don't miss out!",
            "Act now! Limited time discount on all products! 90% OFF!",
            "Limited time! Buy one get three free!",
            "Best deals ever! 80% discount on everything!",
            
            # Money/Work from home
            "Make money fast! Work from home and earn $5000 per week!",
            "Get rich quick! Investment opportunity with guaranteed returns!",
            "Make money online! Easy steps to become rich!",
            "Work from home and earn $10,000 monthly! No experience needed!",
            "Passive income secrets! Make money while you sleep!",
            "Free money! No strings attached!",
            
            # Phishing/Security
            "URGENT: Your bank account has been compromised. Click here to verify!",
            "Your account will be suspended! Verify now to prevent lockout!",
            "Security alert: Unusual activity detected. Confirm your identity!",
            "Your PayPal account is limited. Update your information now!",
            "Apple ID locked! Click here to unlock your account!",
            "Your computer is infected! Download our antivirus now!",
            
            # Nigerian/419 scams
            "Nigerian prince needs your help. $10 million reward!",
            "I am a lawyer representing a deceased client. $15 million inheritance!",
            "Wire transfer needed urgently! Help me move funds!",
            "Your inheritance awaits! Contact lawyer immediately!",
            "Beneficiary notification: You are next of kin to $8.5 million!",
            
            # Credit/Loans
            "You've been pre-approved for a credit card with $50,000 limit!",
            "Guaranteed loan approval! Bad credit OK!",
            "Get $100,000 loan today! No credit check!",
            
            # Crypto/Investment
            "Bitcoin investment opportunity! 1000% returns guaranteed!",
            "Crypto trading secret: Turn $100 into $10,000!",
            "Guaranteed returns on your investment! Act now!",
            "Double your Bitcoin in 24 hours! Guaranteed!",
            
            # Casino/Gambling
            "Free casino bonus! Double your money today!",
            "Online casino: $500 free chips! Play now!",
            "Bet now and win big! 100% bonus on first deposit!",
            "Free spins! Spin the wheel and win $10,000!",
            
            # Dating scams
            "Hot singles in your area! Click to meet them now!",
            "Singles in your city want to meet you tonight!",
            "Find love now! Beautiful women waiting for you!",
            
            # General spam
            "You're a winner! Call now to claim your prize!",
            "Congratulations winner! You have been selected!",
            "URGENT ACTION REQUIRED! Don't miss this opportunity!",
            "This is not spam! Real opportunity inside!",
            "Click here for a surprise! You won't believe it!",
        ]
        
        # Expanded ham (non-spam) samples (50+ samples)
        ham_samples = [
            # Meeting/Work
            "Hi John, can we meet for lunch tomorrow at noon?",
            "Please find attached the quarterly report for your review.",
            "Thanks for your email. I'll get back to you by end of day.",
            "The meeting has been rescheduled to 3 PM on Friday.",
            "Here's the project update you requested.",
            "Can you please review the attached document?",
            "Reminder: Team meeting at 10 AM tomorrow.",
            "Here are the notes from today's meeting.",
            "Could you please send me the updated schedule?",
            "I'll review the proposal and get back to you.",
            "Here's the link to the shared document.",
            "Can we schedule a call for tomorrow?",
            "Please confirm your attendance for the event.",
            "The deadline has been extended to next Friday.",
            "I've completed the task you assigned.",
            "Let me know when you're available to call.",
            
            # Personal
            "Happy birthday! Wishing you a wonderful day!",
            "I'll be out of office next week for vacation.",
            "Thanks for the quick response!",
            "Great job on the presentation yesterday!",
            "Thank you for your continued support.",
            "Hope you're doing well! Let's catch up soon.",
            "See you at the party this weekend!",
            "Thinking of you. Hope everything is going great!",
            
            # Professional communication
            "I hope this email finds you well.",
            "Please let me know if you have any questions.",
            "Looking forward to our discussion next week.",
            "Thank you for your purchase. Your order is confirmed.",
            "Your order has been shipped and will arrive in 3-5 days.",
            "Your subscription has been renewed successfully.",
            "Thank you for contacting customer support.",
            "We received your feedback and appreciate your input.",
            "Your ticket has been assigned to our support team.",
            "Your request has been processed successfully.",
            
            # Newsletters (legitimate)
            "Here's our weekly newsletter with the latest updates.",
            "New blog post: 10 tips for better productivity.",
            "Monthly report: Your account summary for December.",
            "Your favorite items are back in stock!",
            "New features added to your dashboard.",
            
            # Transactional emails
            "Your password was successfully changed.",
            "Login from a new device detected. Was this you?",
            "Your bill is due on January 15th.",
            "Payment received. Thank you for your purchase.",
            "Your flight booking is confirmed for December 25th.",
            "Your appointment is scheduled for tomorrow at 2 PM.",
            "Your package has been delivered.",
            "Your refund has been processed.",
            
            # Collaboration
            "I've shared a Google Doc with you.",
            "Can you review my pull request when you have time?",
            "The code review is complete. LGTM!",
            "I pushed the fix to the staging branch.",
            "Let's discuss this in our next standup.",
            "I've updated the Jira ticket with the latest info.",
            
            # Casual work emails
            "Coffee later? My treat!",
            "Did you see the game last night?",
            "Team lunch on Friday - who's in?",
            "Running late, will be there in 10 minutes.",
            "Thanks for covering for me yesterday.",
        ]
        
        # Combine data
        texts = spam_samples + ham_samples
        labels = [1] * len(spam_samples) + [0] * len(ham_samples)
        
        # Train
        self.train(texts, labels)
        print(f"Model trained with {len(texts)} samples ({len(spam_samples)} spam, {len(ham_samples)} ham)")
    
    def predict(self, text: str) -> Tuple[bool, float, float]:
        """
        Predict if text is spam using hybrid approach:
        1. ML model prediction
        2. Keyword-based boost
        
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
            
            # ML Prediction
            prediction = self.classifier.predict(text_tfidf)[0]
            probabilities = self.classifier.predict_proba(text_tfidf)[0]
            
            ml_spam_probability = probabilities[1] if len(probabilities) > 1 else probabilities[0]
            ml_confidence = max(probabilities)
            
            # Keyword-based boost
            keyword_boost = self._calculate_keyword_boost(text)
            
            # Combine ML prediction with keyword boost (hybrid approach)
            # Use weighted combination: 50% ML + 50% keyword boost if keywords present
            if keyword_boost > 0:
                # If spam keywords detected, boost the score significantly
                combined_score = (ml_spam_probability * 0.4) + (keyword_boost * 0.6)
                # Ensure minimum score if strong keywords detected
                if keyword_boost >= 0.4:
                    combined_score = max(combined_score, 0.75)
                elif keyword_boost >= 0.2:
                    combined_score = max(combined_score, 0.50)
            else:
                combined_score = ml_spam_probability
            
            # Cap at 1.0
            combined_score = min(combined_score, 1.0)
            
            # Determine if spam (threshold 0.5)
            is_spam = combined_score >= 0.5
            
            # Confidence is higher when ML and keywords agree
            if keyword_boost > 0 and ml_spam_probability > 0.3:
                combined_confidence = min(ml_confidence + 0.1, 1.0)
            else:
                combined_confidence = ml_confidence
            
            print(f"ML Score: {ml_spam_probability:.2f}, Keyword Boost: {keyword_boost:.2f}, Combined: {combined_score:.2f}")
            
            return is_spam, float(combined_score), float(combined_confidence)
            
        except Exception as e:
            print(f"Prediction error: {e}")
            return self._keyword_fallback(text)
    
    def _keyword_fallback(self, text: str) -> Tuple[bool, float, float]:
        """Fallback keyword-based spam detection"""
        keyword_boost = self._calculate_keyword_boost(text)
        
        # For fallback, use keyword boost directly
        spam_score = keyword_boost
        is_spam = spam_score >= 0.3  # Lower threshold for fallback
        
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
        "Congratulation! You won 1.000.000$ Click here to get it now!",
        "Your order has been shipped and will arrive tomorrow.",
    ]
    
    print("\n" + "="*60)
    print("SPAM DETECTION TEST")
    print("="*60)
    
    for email in test_emails:
        is_spam, score, conf = detector.predict(email)
        status = "🚨 SPAM" if is_spam else "✅ HAM"
        print(f"\n{status} (Score: {score:.1%}, Confidence: {conf:.1%})")
        print(f"   Email: {email[:60]}...")
