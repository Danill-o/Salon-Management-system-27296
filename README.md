# Final_Exam_Webtech_Salon_Magement_System

Salon Management System

A full-stack salon management application with a React frontend, a Java 21 / Spring Boot REST API, and a PostgreSQL database. It supports customer registration and sign-in, salon service and stylist catalogues, appointment booking and availability checks, customer and staff administration, and mobile-money payment initiation.

Table of Contents

- Features
  
- Technology Stack
  
- Architecture
  
- Project Structure
  
- Requirements
  
- Database Setup
  
- Configure the Backend
  
- Run the Backend
  
- Configure and Run the React Frontend
  
- API Overview
  
- Authentication and Roles
  
- Payments
  
- Run Tests
  
- Troubleshooting
  
- Security Notes

  Features
  
Customer-facing frontend

- Browse salon services, prices, stylists and available appointment times.
  
- Register and sign in to a customer account.
  
- Book appointments and view appointment information from the customer account area.
  
- Reschedule or cancel appointments where allowed by the application.
  
- Continue to checkout and request mobile-money payment.
  
- View salon information, gallery content, offers, reviews and frequently asked questions where configured in the frontend.
  
Administration and staff workflows


- Manage salon services, staff/stylists, customers and bookings.
  
- View booking and reporting screens in the administration area.
  
- Assign services to staff where applicable.
  
- Update appointment status through the API's staff/admin workflow.
  
Backend services


- REST endpoints returning and accepting JSON.
  
- PostgreSQL persistence through Spring Data JPA.
  
- JWT bearer-token authentication and role-based endpoint access.
  
- Appointment availability checks and conflict handling.
  
- Input validation and structured API error responses.
  
- MTN Mobile Money and Airtel Money payment integration points, with a demo mode for local development.
  
