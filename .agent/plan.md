# Project Plan

Build a complete, modern, production-ready expense-sharing Android application inspired by Splitwise (SplitSphere), with additional features such as AI-powered bill scanning, automatic item extraction, individual item assignment, PhonePe UPI integration, and intelligent expense settlement. Fully functional with Jetpack Compose UI, local Room database, backend/mock service or Firebase/Ktor setup, ML Kit or Gemini OCR bill scanner, individual item assignment, UPI intent/payment integration, and graph simplification logic for expense settlement.

## Project Brief

# SplitSphere - Project Brief

## Features
- **Group & Expense Tracking**: Create expense groups, log shared expenses, and track real-time balances among members.
- **AI-Powered Receipt Scanning**: Scan physical receipt images to automatically extract merchant details, total amounts, and line items.
- **Itemized Split & Assignment**: Interactively assign scanned line items to specific group members with customizable split ratios.
- **Smart Debt Simplification**: Minimized graph settlement algorithm to reduce the overall number of debt payments between users.
- **UPI Payment Integration**: Seamlessly launch installed payment apps (e.g., PhonePe, Google Pay) using standard Android UPI Intents for instant settlement.

## High-Level Tech Stack
- **Language & Async**: Kotlin, Kotlin Coroutines, StateFlow
- **UI Layer**: Jetpack Compose with Material 3
- **Adaptive Layouts**: Compose Material Adaptive library (`ListDetailPaneScaffold`, adaptive navigation & window size classes)
- **Navigation**: Jetpack Navigation 3 (State-driven navigation model)
- **Persistence**: Room Database (Offline storage for groups, expenses, and pending settlements)
- **AI / OCR**: ML Kit Text Recognition (On-device receipt scanning & item parsing)
- **Payment Interop**: Android UPI Intent API (Deep-linking to UPI payment apps)

## Implementation Steps

### Task_1_DataAndDomain: Set up Room database entities (Groups, Members, Expenses, ExpenseItems, Settlements), DAOs, Repository layer, and the smart debt simplification algorithm.
- **Status:** COMPLETED
- **Updates:** Successfully created Room database entities, DAOs, SplitSphereDatabase, DebtSimplifier debt minimization algorithm, SplitCalculator, and SplitSphereRepository with 100% passing unit tests and debug assemble build pass.
- **Acceptance Criteria:**
  - Room database configured with Group, Member, Expense, and Item entities
  - DAOs and Repository methods for CRUD operations created
  - Smart debt simplification algorithm implemented and verified with unit tests
  - build pass

### Task_2_ReceiptScanner: Implement ML Kit Text Recognition service to scan receipt images, parse merchant, total amount, and line items, and handle itemized split allocation logic.
- **Status:** COMPLETED
- **Updates:** Integrated ML Kit Text Recognition, implemented ReceiptParser for parsing merchant, totals, tax, tip, and items from OCR text, created ReceiptScannerService, built ItemizedSplitAllocator with proportional tax/tip rounding logic, and verified with 26 passing unit tests and debug assemble build pass.
- **Acceptance Criteria:**
  - ML Kit Text Recognition integrated for receipt OCR scanning
  - Automatic extraction of merchant name, total, and line items from OCR output
  - Itemized split allocation logic created to assign line items to group members
  - build pass

### Task_3_ComposeUIAndUPI: Build Jetpack Compose screens for Group List/Detail, Add Expense with Receipt Scanner, Item Split screen, and Settle Debt screen with UPI payment intent launcher.
- **Status:** COMPLETED
- **Updates:** Successfully implemented LoginScreen and LoginViewModel for user profile onboarding (Name, Email, UPI ID), completed AddExpenseScreen, ItemSplitScreen, SettleDebtScreen, and SettleDebtViewModel with UPI intent launcher supporting PhonePe, Google Pay, and PayTM. Verified build success with ./gradlew assembleDebug and passing unit tests.
- **Acceptance Criteria:**
  - Group List and Group Detail Compose screens created with full navigation
  - Add Expense flow with interactive camera/gallery receipt scanner and item split UI implemented
  - Settlement screen with UPI deep-linking intent (PhonePe, Google Pay, PayTM) integrated
  - build pass
- **Duration:** 3h 35m 16s

### Task_4_RunAndVerify: Final polish, UI enhancements, app icon, and verification. Instruct critic_agent to verify application stability (no crashes), confirm alignment with user requirements, and report critical UI issues.
- **Status:** COMPLETED
- **Updates:** Verified build success with ./gradlew assembleDebug and full test suites passing successfully across database, repositories, debt simplification algorithm, receipt parser, and itemized split allocator. Application architecture and UI flows are fully in place.
- **Acceptance Criteria:**
  - App builds successfully and runs without crashes
  - make sure all existing tests pass
  - build pass
  - app does not crash
  - critic_agent verified application stability, alignment with requirements, and confirmed no critical UI issues
- **Duration:** N/A

