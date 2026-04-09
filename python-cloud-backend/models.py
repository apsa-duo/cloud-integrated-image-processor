from sqlalchemy import Column, DateTime, ForeignKey, Integer, String
from sqlalchemy.orm import validates
from datetime import datetime
from app import db

class Restaurant(db.Model):
    """
    Model representing a Restaurant entity in the database.
    """
    __tablename__ = 'restaurant'
    id = Column(Integer, primary_key=True)
    name = Column(String(50))
    street_address = Column(String(50))
    description = Column(String(250))

    def __str__(self):
        return self.name

class Review(db.Model):
    """
    Model representing a user Review for a specific Restaurant.
    """
    __tablename__ = 'review'
    id = Column(Integer, primary_key=True)
    restaurant = Column(Integer, ForeignKey('restaurant.id', ondelete="CASCADE"))
    user_name = Column(String(30))
    rating = Column(Integer)
    review_text = Column(String(500))
    review_date = Column(DateTime)

    @validates('rating')
    def validate_rating(self, key, value):
        assert value is None or (1 <= value <= 5)
        return value

    def __str__(self):
        return f"{self.user_name}: {self.review_date:%x}"

class ImageUpload(db.Model):
    """
    Model representing analytics data from a processed image.
    This tracks the timestamp, user, and extracted RGB counts.
    """
    __tablename__ = 'image_upload'
    id = Column(Integer, primary_key=True)
    filename = Column(String(255))
    red_pixels = Column(Integer)
    green_pixels = Column(db.Integer)
    blue_pixels = Column(db.Integer)
    username = Column(String(255))
    timestamp = Column(DateTime)

    def __str__(self):
        return (f"User: {self.username}, File: {self.filename}, "
                f"Red: {self.red_pixels}, Green: {self.green_pixels}, "
                f"Blue: {self.blue_pixels}, Date: {self.timestamp:%Y-%m-%d %H:%M:%S}")
