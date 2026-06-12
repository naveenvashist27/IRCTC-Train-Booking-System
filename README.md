# IRCTC-Train-Booking-System
# 🚆 IRCTC Train Booking System

A Java-based console application that simulates the core functionalities of an online train reservation system similar to IRCTC. The project allows users to register, log in, search trains, book seats, view bookings, and cancel reservations while storing data persistently using JSON files.

## 📌 Features

* User Signup and Login Authentication
* Secure Password Hashing
* Search Trains by Source and Destination
* View Available Seats
* Book Train Seats
* Generate Unique Ticket IDs
* Fetch User Bookings
* Cancel Existing Bookings
* Persistent Data Storage using JSON Files
* Maven Project Structure

## 🛠️ Tech Stack

* Java
* Maven
* Jackson Databind
* JSON File Storage
* Git & GitHub
* Object-Oriented Programming (OOP)

## 📂 Project Structure

```text
src/
├── entities/
│   ├── User.java
│   ├── Train.java
│   └── Ticket.java
│
├── services/
│   ├── UserBookingService.java
│   └── TrainService.java
│
├── util/
│   └── UserServiceUtil.java
│
└── localDb/
    ├── users.json
    └── trains.json
```

## 🚀 Functionalities

### User Management

* User Registration
* User Login
* Password Hashing and Verification

### Train Operations

* Search trains based on source and destination
* View train details and station timings
* Check seat availability

### Ticket Operations

* Book seats
* Generate unique tickets using UUID
* View all booked tickets
* Cancel booked tickets

## 💡 Concepts Practiced

* Object-Oriented Programming
* Encapsulation
* Constructor Design
* Java Collections Framework
* File Handling
* JSON Serialization & Deserialization
* Stream API
* Optional Class
* Exception Handling
* Maven Dependency Management
* Git & GitHub Workflow

## 📈 Future Improvements

* Admin Panel
* Waiting List Management
* Seat Auto Allocation
* Fare Calculation
* Journey Date Validation
* Database Integration (MySQL/PostgreSQL)
* Spring Boot REST APIs
* Web-Based User Interface

## 🎯 Learning Outcome

This project helped me gain hands-on experience with Java application development, Maven project management, JSON-based persistence, Git version control, and real-world software design principles by building a simplified train reservation system from scratch.
