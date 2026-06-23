# AWS Flash Cards

## 1. Executive Summary

AWS Flash Cards is a collaborative web platform that lets registered users build and curate a shared knowledge base for AWS certifications. Each card captures a single piece of exam-prep value — a service tip, a concept explanation, or an exam question/strategy — written in markdown and optionally illustrated with one representative image. Any registered user can enrich existing cards with comments and external reference links, and the most useful contributions rise to the top through community upvotes.

The platform turns scattered, individual study notes into a single searchable resource that grows in quality as it grows in size. A point-based gamification layer rewards contributors whose comments and references are upvoted by peers, and a continuously updated top-10 leaderboard fosters healthy competition. The result is a self-curating exam-prep companion that helps candidates pass any AWS certification — Cloud Practitioner, Solutions Architect, Developer, SysOps, specialty exams — more efficiently than working alone.

## 2. Problem and Opportunity

**The Problem**

**Knowledge fragmentation across the AWS certification ecosystem**
- AWS offers 12+ active certifications spanning 200+ services
- Candidates collect notes in personal Notion docs, scratchpads, and bookmarks that nobody else can benefit from
- Re-finding a tip written six months ago is harder than re-googling it from scratch

**Repetitive question-strategy rediscovery**
- Exam questions reuse recognizable patterns (S3 storage class trade-offs, IAM trust policies, VPC peering vs. Transit Gateway), but each candidate re-derives the strategy alone
- No shared collection of "how to spot this question type and what AWS is testing"

**Low-signal study material outside the platform**
- High-value tips are scattered across YouTube comments, blog posts, and Reddit threads
- No community-driven mechanism surfaces the best tip or reference for a given AWS topic

**No incentive to share private notes**
- Practitioners who write great study material rarely publish it because there is no reward loop
- The community misses out on field-tested knowledge that would help others pass

**The Opportunity**

AWS Flash Cards consolidates exam-prep knowledge into typed, searchable cards (Service Tip, Concept Explanation, Exam Question/Strategy). Any registered user can contribute comments and reference links to any card, and the upvote-driven point system rewards contributors whose enrichments peers validate as useful. The continuously refreshed top-10 leaderboard sustains engagement and surfaces the most active community members, creating a self-curating knowledge base that improves with every interaction.

## 3. Target Audience

### Primary Users

**AWS Certification Candidate**
- Studying for one or more AWS certifications (CCP, SAA, DVA, SOA, specialty exams)
- Browses cards in short study sessions to discover tips and exam strategies
- Wants a fast way to find "the trick" for a topic without reading 30-minute blog posts

**AWS Practitioner / Mentor**
- Already certified or works hands-on with AWS daily
- Creates cards to share field-tested tips and references the best external content
- Motivated by recognition on the leaderboard and helping peers progress through certifications

### Behavioral Profile

- Comfortable reading markdown and technical content with code blocks
- Visits the platform in short, repeated sessions (study breaks, commutes, before exams)
- Values concise, well-sourced content over long-form text
- Trusts community validation (upvote counts) as a primary quality signal
- Logged in continuously — sessions persist for 30 days

## 4. Objectives

**Build a self-curating AWS exam-prep knowledge base**
- 500+ published cards spanning all major certification topics within 6 months of launch
- At least one upvoted comment or reference attached to 60% of cards within 3 months of launch

**Sustain contributor engagement through gamification**
- 30% of registered users post at least one contribution (card, comment, or reference) per month
- Top-10 leaderboard rotates by at least 30% of its entries over any 30-day window

**Deliver fast, reliable card discovery**
- Card listing renders within 1.5s on a library of up to 5,000 cards
- Full-text search returns results within 800ms on libraries up to 5,000 cards

**Protect contributor data and content ownership**
- 100% of cards are editable and deletable only by their original author
- Zero unintended card-data loss across upload and delete flows during the pilot period (first 90 days)

## 5. User Stories

### F01. User Authentication
- As a user, I want to register with email and password so that I can access the platform
- As a user, I want to log in with my credentials so that I can resume my activity
- As a user, I want to reset my password via email so that I can recover access if I forget it
- As a user, I want to log out so that my session ends on shared devices

### F02. Card Management
- As a user, I want to create a card with a title, markdown body, content type, and optional image so that I can share a piece of AWS knowledge
- As a user, I want to edit my own cards so that I can correct mistakes or improve clarity
- As a user, I want to delete my own cards so that I can remove outdated content
- As a user, I want to upload an image that represents the card's topic so that the card is visually identifiable
- As a user, I want to preview the rendered markdown while writing so that I can verify formatting before publishing

### F03. Card Browsing and Search
- As a user, I want to browse all cards on a listing page so that I can discover content
- As a user, I want to perform a full-text search across card titles and bodies so that I can find specific topics quickly
- As a user, I want to open a card's detail view so that I can read its full content, comments, and references

### F04. Comments
- As a user, I want to post a comment on any card so that I can ask questions or add clarifications
- As a user, I want to edit my own comments so that I can correct typos
- As a user, I want to delete my own comments so that I can retract what I wrote
- As a user, I want to see each comment's author and timestamp so that I know who wrote what and when

### F05. Reference Links
- As a user, I want to add a reference link (title + URL) to any card so that I can point peers to enriching material
- As a user, I want to delete references I contributed so that I can retract a broken or bad link
- As a user, I want to see who contributed each reference and click to open the URL so that I can verify and access the source

### F06. Upvoting System
- As a user, I want to upvote a comment so that I can signal it is helpful
- As a user, I want to upvote a reference so that I can signal it is valuable
- As a user, I want to remove my upvote so that I can change my mind
- As a user, I want to see the upvote count and whether I already upvoted so that I understand community sentiment

### F07. Gamification and Leaderboard
- As a user, I want to see my current point total so that I know my contribution standing
- As a user, I want to view the top-10 contributors with their points and contribution breakdown so that I can see who leads the community
- As the system, I want to atomically adjust a contributor's points each time an upvote is added or removed so that the leaderboard reflects current activity

### F08. User Profile
- As a user, I want to view my profile listing all cards, comments, and references I have contributed so that I can review my history
- As a user, I want to see my total points and current leaderboard position on my profile so that I can track my standing

### F09. In-App Notifications
- As a user, I want to receive an in-app notification when someone comments on one of my cards so that I can respond
- As a user, I want to receive an in-app notification when someone upvotes my comment or reference so that I see my contribution was valued
- As a user, I want to open a notification bell and see all unread notifications so that I can review them in one place
- As a user, I want to mark notifications as read so that I can clear the unread badge

## 6. Functionalities

### F01. User Authentication

**Capabilities:**
- Email/password registration with email format validation, password minimum 8 characters including at least 1 letter and 1 number, unique email per account, unique display name (3-30 chars) per account
- Login with email + password; session via HTTP-only cookie with 30-day rolling expiry
- Password reset via single-use token sent by email, valid for 30 minutes
- Logout invalidates the current session cookie
- Account lockout after 5 failed login attempts within a rolling 15-minute window; lockout lasts 15 minutes

**Experience:**
- Registration form: email, password, password confirmation, display name. On submit: validate fields, create account, auto-login, redirect to the card listing.
- Login form: email, password, "Forgot password" link. On success, redirect to the card listing.
- Password reset: user enters email → email sent with reset link → new-password form → confirmation screen → redirect to login.
- Display name is shown publicly on cards, comments, references, and the leaderboard.

**Error Handling:**
- "Email already registered" — show inline error and link to login
- "Password does not meet requirements" — list which rule failed (length, letter, number)
- "Invalid credentials" — generic message that does not reveal whether the email exists
- "Account temporarily locked. Try again in 15 minutes."
- "Reset link expired or already used. Request a new one."

### F02. Card Management

**Provides:**
- Card record (id, title, body in markdown, content type, image URL, author username, created/updated timestamps) (used by F03, F08)
- Card id for foreign-key references (used by F04, F05)
- Card title for cross-feature references (used by F09)

**Capabilities:**
- Card fields: title (max 120 chars), body (markdown, max 10,000 chars), content type (one of: Service Tip, Concept Explanation, Exam Question/Strategy), optional image (JPG, PNG, or WEBP, max 5MB)
- Only the original author can edit or delete their own cards
- Delete is hard delete with cascade removal of the card's comments and references; points already earned by other users on those contributions remain
- Image stored in object storage; the card record references the image URL
- Cards cannot be created without title, body, and content type
- Markdown rendering supports headings, bold/italic, lists, inline links, fenced code blocks with a language hint, and inline code

**Experience:**
- "New Card" button on the card listing opens a full-page form: content type radio selector, title input, markdown editor with a live preview tab, image drop zone, "Publish" button
- Edit flow reuses the same form, prefilled with the card's current values; "Save" returns the user to the card detail view
- Delete shows a confirmation modal: "This will permanently delete this card, including its N comments and M references. Continue?" with Cancel and Delete buttons
- Image upload shows a thumbnail preview after a successful upload; the user can remove and re-upload before publishing

**Error Handling:**
- "Title required" / "Body required" / "Content type required" with inline highlights
- "Image exceeds 5MB" — show actual file size; reject the upload
- "Unsupported image format. Use JPG, PNG, or WEBP."
- "You can only edit your own cards" — server returns 403 for non-authors hitting the edit URL
- "Card deletion failed. Please try again." — leave the card intact on failure and offer a retry

### F03. Card Browsing and Search

**Consumes:**
- F02: card title, body, content type, image URL, author username, timestamps

**Capabilities:**
- Card listing displays cards in a grid of card tiles (title, content type label, image thumbnail, author display name, comment count, total upvote count across comments + references)
- Default order: newest first by card creation timestamp
- Pagination: 20 cards per page
- Full-text search across card title and body, case-insensitive, with the matched term highlighted in a snippet preview
- Card detail view shows title, content type badge, markdown-rendered body, image (if any), author + timestamp, comments section, references section

**Experience:**
- Card listing has a prominent search input at the top; typing triggers a query after 300ms debounce, or immediately on Enter
- Clicking a card tile navigates to the detail view at `/cards/<id>`
- Detail view stacks the body, then the references section, then the comments section, all visible by default
- "Edit" and "Delete" buttons appear on the detail view only when the viewer is the author

### F04. Comments

**Consumes:**
- F02: card id (to attach a comment to a card)

**Provides:**
- Comment record (id, card id, author username, body, upvote count, created/updated timestamps) (used by F06, F08, F09)

**Capabilities:**
- Comment body: plain text (no markdown), 1-1,000 characters
- The author can edit and delete their own comments at any time
- Edited comments display an "(edited)" marker next to the timestamp
- Comments on a deleted card are removed (cascade)
- Comments listed under a card in chronological order (oldest first), paginated 20 per page

**Experience:**
- A textarea at the bottom of the comments section accepts a new comment; "Post" button is enabled only when the body is non-empty
- Each comment row shows: author display name, timestamp, body, upvote button + count, and (for the comment's author only) Edit / Delete actions
- Editing replaces the body with an editable textarea and Save / Cancel buttons
- Delete asks for confirmation in a modal

**Error Handling:**
- "Comment cannot be empty"
- "Comment must be 1,000 characters or fewer"
- "You can only edit your own comments" — enforced server-side; UI hides controls for non-owners
- "Failed to post comment. Please try again."

### F05. Reference Links

**Consumes:**
- F02: card id (to attach a reference to a card)

**Provides:**
- Reference record (id, card id, contributor username, title, URL, upvote count, created timestamp) (used by F06, F08)

**Capabilities:**
- Reference fields: title (3-150 chars), URL (must begin with `http://` or `https://`, valid URL format, max 2,000 chars)
- Any registered user can add references to any card
- Only the reference contributor can delete their own reference
- References on a deleted card are removed (cascade)
- A maximum of 50 references per card

**Experience:**
- "Add reference" button in the references section opens an inline form: title input, URL input, Add and Cancel buttons
- Each reference row shows: title as a clickable link (opens in a new tab with `rel="noopener noreferrer"`), URL host, contributor display name, upvote button + count, and Delete action (only for the contributor)
- Delete asks for confirmation in a modal

**Error Handling:**
- "Title and URL are required"
- "URL must start with http:// or https://"
- "This card already has 50 references"
- "You can only delete references you contributed"

### F06. Upvoting System

**Consumes:**
- F04: comment id and current upvote count
- F05: reference id and current upvote count

**Provides:**
- Upvote events (target type [comment | reference], target id, parent card id, voter username, action [added | removed]) (used by F07, F09)

**Capabilities:**
- A user can upvote a given comment or reference at most once
- A user cannot upvote their own comment or reference
- Toggling: clicking the upvote button while already upvoted removes the upvote
- Upvote count updates optimistically on the client and reconciles with the server response

**Experience:**
- Upvote button: an arrow or heart icon next to the upvote count; filled state when the current user has upvoted, outlined otherwise
- Hover tooltip: "Upvote" or "Remove upvote"
- On own comment/reference: the button is disabled with a tooltip "You can't upvote your own contribution"

**Error Handling:**
- "You can't upvote your own contribution" — UI prevents and server enforces
- "Failed to register upvote. Please try again." — revert optimistic UI state on failure

### F07. Gamification and Leaderboard

**Consumes:**
- F06: upvote events (target type, target id, voter username, action)

**Provides:**
- User point total and contribution counts (cards authored, comments authored, references contributed) (used by F08)

**Capabilities:**
- Each `added` upvote event on a user's comment or reference grants +1 point to the contributor; each `removed` event subtracts 1 point
- Self-upvotes are not possible (enforced by F06) and therefore cannot affect points
- Top-10 leaderboard ranks users by total points (desc); ties broken by total contributions (desc), then by display name (asc)
- Leaderboard data refreshes on each page load, with a 10-second server-side cache
- Each leaderboard entry shows: rank, display name, total points, cards count, comments count, references count

**Experience:**
- Leaderboard appears on the card listing page as a sidebar or header section, fully visible on desktop, collapsible on mobile
- A user's current point total is also visible in their own profile header
- Leaderboard entries are informational (clicking a name does not navigate, since public profiles are out of scope for v1)

### F08. User Profile

**Consumes:**
- F02: cards authored by the user (id, title, content type, image URL, timestamps)
- F04: comments authored by the user (id, body, card id of host card, upvote count)
- F05: references contributed by the user (id, title, URL, card id of host card, upvote count)
- F07: user's point total and current leaderboard rank

**Capabilities:**
- Profile route `/profile` shows only the current authenticated user's own data
- Three sections: My Cards, My Comments, My References — each paginated 20 items per page
- Each item links back to the card detail view (and, for comments, scrolls to the comment within the detail view)
- Profile header shows display name, total points, and current leaderboard position (or "Not in top 10")

**Experience:**
- Profile is accessible from a header avatar dropdown
- Empty state per section, e.g., "You haven't posted any cards yet. Create your first card!" with a call-to-action button
- Each item displays a thumbnail (cards) or snippet preview (comments/references) and the upvote count where applicable

### F09. In-App Notifications

**Consumes:**
- F02: card title (to render notification text)
- F04: new comment events (commenter username, comment id, card id) for the card author
- F06: upvote-added events (voter username, target type, target id, parent card id) for the target's owner

**Capabilities:**
- Notification types in v1:
  - "X commented on your card Y"
  - "X upvoted your comment on card Y"
  - "X upvoted your reference on card Y"
- Each notification stores type, related entity ids (card id, comment id or reference id), actor username, timestamp, read/unread flag
- Unread count badge on the bell icon caps display at "9+"
- A user does not generate notifications for their own actions (self-action filter)
- Notifications older than 90 days are automatically purged
- Up to 100 unread notifications retained per user; new notifications beyond the cap evict the oldest unread

**Experience:**
- Bell icon in the header shows the unread count as a numeric badge
- Clicking the bell opens a dropdown listing the 20 most recent notifications, newest first
- Each notification shows actor display name, action description, target card title, and a relative timestamp ("3 min ago")
- Clicking a notification navigates to the relevant card detail view (and to the relevant comment if applicable) and marks the notification as read
- A "Mark all as read" link at the top of the panel clears the unread badge

## 7. Out of Scope

**Authentication and Identity**
- OAuth / social login (Google, GitHub, etc.)
- Multi-factor authentication
- Email change after registration
- User-uploaded avatars (v1 profiles show display name only)

**Content and Collaboration**
- Wiki-style edits to others' cards (only the original author can edit a card)
- Card categorization by AWS certification or AWS service taxonomy
- Free-form user tags on cards
- Filtering and sorting on the card listing (v1 ships full-text search only)
- Threaded comment replies (v1 supports flat comments only)
- Markdown formatting in comments (plain text only)
- Multiple images per card (v1 supports a single optional image)

**Discovery and Distribution**
- Public read-only access for non-registered visitors
- Public user profile pages visible to other users
- Sharing cards to external platforms (Twitter, LinkedIn, etc.)
- RSS feeds or email digests

**Gamification**
- Points for creating cards or editing cards (v1 uses upvote-driven points only)
- Time-windowed leaderboards (weekly, monthly)
- Badges, medals, levels, or achievement systems
- Bonus point multipliers for verified contributors

**Moderation and Safety**
- User reporting flow for inappropriate content
- Admin/moderator role and admin tooling
- Automated content filtering
- Card edit history / version control

**Notifications**
- Email notifications
- Browser or mobile push notifications
- Per-type notification preferences and granular opt-out controls

## 8. Dependency Graph

| # | Feature | Priority | Dependencies |
|---|---------|----------|--------------|
| F01 | User Authentication | 1 | None |
| F02 | Card Management | 1 | F01 |
| F03 | Card Browsing and Search | 1 | F02 |
| F04 | Comments | 1 | F03 |
| F05 | Reference Links | 1 | F03 |
| F06 | Upvoting System | 1 | F04, F05 |
| F07 | Gamification and Leaderboard | 1 | F06 |
| F09 | In-App Notifications | 2 | F02, F04, F06 |
| F08 | User Profile | 2 | F02, F04, F05, F07 |

### Foundation Features
These features set up shared project infrastructure. In a greenfield project they must be implemented sequentially before or alongside any feature that depends on them:
- **F01 User Authentication** — scaffolds the base web app (framework setup, routing, global layout, session/cookie middleware) and the persistence layer (database connection, ORM initialization, user schema) that every later feature relies on

### Execution Waves
Features within the same wave can be built in parallel. A wave starts only after every feature in earlier waves is complete.

**Note:** Foundation features (see "Foundation Features" above) cannot run in parallel in a greenfield project even if they appear together in a wave — they share scaffolding files and must be implemented sequentially until the base is in place.

- **Wave 1**: F01
- **Wave 2**: F02
- **Wave 3**: F03
- **Wave 4**: F04, F05
- **Wave 5**: F06
- **Wave 6**: F07, F09
- **Wave 7**: F08

### Priority levels
- **1** = Essential — product does not work without it
- **2** = Important — significant value addition
- **3** = Desirable — incremental improvement

```mermaid
graph TD
  F01[F01 Auth] --> F02[F02 Cards]
  F02 --> F03[F03 Browsing]
  F03 --> F04[F04 Comments]
  F03 --> F05[F05 References]
  F04 --> F06[F06 Upvoting]
  F05 --> F06
  F06 --> F07[F07 Leaderboard]
  F02 --> F09[F09 Notifications]
  F04 --> F09
  F06 --> F09
  F02 --> F08[F08 Profile]
  F04 --> F08
  F05 --> F08
  F07 --> F08
```

## 9. Acceptance Criteria

### F01. User Authentication
- [ ] User can register with a valid email and a password meeting the 8-char + letter + number rule
- [ ] Duplicate email registration returns "Email already registered" without creating a duplicate account
- [ ] Successful login persists a 30-day session via an HTTP-only cookie
- [ ] Invalid credentials show a generic error message that does not reveal whether the email exists
- [ ] 5 failed login attempts within 15 minutes lock the account; lockout expires after 15 minutes
- [ ] Password reset email contains a single-use token valid for 30 minutes
- [ ] Expired or reused reset tokens are rejected with a clear message
- [ ] Logout invalidates the session cookie and redirects to the login screen

### F02. Card Management
- [ ] User can create a card with title, body, content type, and optional image
- [ ] Required fields (title, body, content type) are validated before submission
- [ ] Image uploads above 5MB or in formats other than JPG/PNG/WEBP are rejected with a specific error
- [ ] Only the card's author can access the edit and delete actions
- [ ] Deleting a card cascade-removes its comments and references, but contributor points on those items remain
- [ ] Markdown preview correctly renders headings, lists, inline links, and fenced code blocks
- [ ] A non-author hitting the edit URL receives a 403 response

### F03. Card Browsing and Search
- [ ] Card listing renders 20 cards per page in newest-first order
- [ ] Card tile shows title, content type, image thumbnail, author display name, comment count, and total upvote count
- [ ] Full-text search matches both title and body, case-insensitively, and highlights the matched term
- [ ] Search input triggers a query 300ms after the last keystroke or immediately on Enter
- [ ] Card detail view at `/cards/<id>` displays the markdown-rendered body, image, comments, and references
- [ ] Edit and Delete buttons appear on the detail view only when the viewer is the author

### F04. Comments
- [ ] User can post a comment between 1 and 1,000 characters
- [ ] Comments are listed oldest first with 20 per page
- [ ] Author can edit or delete own comment; an "(edited)" marker appears after edits
- [ ] Non-author cannot access edit/delete controls (hidden in UI and rejected server-side)
- [ ] Empty comment submission is rejected with "Comment cannot be empty"
- [ ] Comments are removed when the host card is deleted

### F05. Reference Links
- [ ] User can add a reference with title (3-150 chars) and a valid `http://` or `https://` URL
- [ ] Any registered user can contribute references to any card
- [ ] Only the reference contributor can delete that reference
- [ ] A card with 50 references rejects the 51st with "This card already has 50 references"
- [ ] Reference links open in a new tab with `rel="noopener noreferrer"`
- [ ] References are removed when the host card is deleted

### F06. Upvoting System
- [ ] User can upvote a comment or reference exactly once
- [ ] User cannot upvote their own comment or reference (button disabled with explanatory tooltip)
- [ ] Clicking the upvote button when already upvoted removes the upvote
- [ ] Upvote count updates optimistically and reconciles with the server response
- [ ] On a server error, the optimistic upvote change is reverted and the user sees an error message

### F07. Gamification and Leaderboard
- [ ] Each upvote-added event on a user's comment or reference grants +1 point; each upvote-removed event subtracts 1
- [ ] Self-upvote attempts do not affect points (prevented by F06)
- [ ] Top-10 leaderboard ranks by points (desc), tie-broken by total contributions (desc), then by display name (asc)
- [ ] Each leaderboard entry shows rank, display name, points, and counts of cards, comments, and references
- [ ] Leaderboard appears on the card listing page and refreshes on each page load (within a 10-second server-side cache window)

### F08. User Profile
- [ ] `/profile` shows three sections — My Cards, My Comments, My References — each paginated 20 items per page
- [ ] Profile header shows display name, total points, and current leaderboard position (or "Not in top 10")
- [ ] Each item links back to its host card detail view
- [ ] Empty sections show a clear empty state with a call-to-action button

### F09. In-App Notifications
- [ ] Card author receives a notification when another user comments on their card
- [ ] Comment or reference owner receives a notification when another user upvotes their contribution
- [ ] Self-actions do not generate notifications
- [ ] Bell icon displays an unread count badge with a "9+" display cap
- [ ] Clicking the bell opens a dropdown with the 20 most recent notifications
- [ ] Clicking a notification navigates to the relevant card detail view and marks the notification as read
- [ ] "Mark all as read" clears the unread badge
- [ ] Notifications older than 90 days are automatically purged

### Cross-Feature Integration
- [ ] Cards created in F02 appear in the card listing and detail view (F03) with title, body, content type, image, author, and timestamps correctly rendered
- [ ] Comments posted in F04 are associated with the correct card from F02 and appear on that card's detail view (F03)
- [ ] References added in F05 are associated with the correct card from F02 and appear on that card's detail view (F03)
- [ ] Upvote actions in F06 increment or decrement the upvote count on the targeted comment (F04) or reference (F05) and persist across page reloads
- [ ] Each upvote-added/removed event from F06 triggers exactly +1/-1 to the contribution owner's point total in F07
- [ ] Profile in F08 reflects the viewing user's current cards (F02), comments (F04), references (F05), and point total + leaderboard rank (F07)
- [ ] New comment events from F04 generate notifications in F09 for the card author with the correct card title from F02
- [ ] Upvote-added events from F06 generate notifications in F09 for the target's owner with the correct card title from F02
