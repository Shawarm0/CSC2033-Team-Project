Postgres database implemented using supabase

# Installation:
install docker and docker compose for your system
- docker desktop on windows and mac, install docker and docker compose via command line on linux
install supabase by following the steps at and installing supabase CLI for the desired OS
- https://supabase.com/docs/guides/local-development/cli/getting-started

# Initial Setup:
First:
open migration folder
then run the migration script (bear in mind that this is designed for git bash on Windows and on another OS it may not work)
- migrate.sh
then start the database

# Running the Database:
open database folder in a terminal
to start database run:
- supabase start
to stop the database, run:
- supabase stop

# Accessing the Database:
can look at the database schema by opening
http://127.0.0.1:54323/
in a browser

# Data to Look at:
**look under headings:**
Tables
- indexing
- rls policies
Storage
- bucket for image
    - note: there is a chance that the images will appear but won't render as an actual image inside the bucket, this is a known supabase bug and not something controllable
    - to fix this: (only necessary if trying to run the app and want posts with images to render) upload the images found in migration/storage/post_image/posts into the bucket  
Database
- Functions
- Triggers
- Enumerated types
Edge functions