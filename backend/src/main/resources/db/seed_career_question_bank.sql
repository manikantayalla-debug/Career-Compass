-- Career Compass: Piston-friendly Career Tracks, Technologies, Skills, Topics & Starter MCQ Bank
-- Run in pgAdmin Query Tool on career_compass_db.
-- NOTE: Resets career/question-bank tables so IDs and technology mappings stay clean.

BEGIN;

TRUNCATE TABLE
    mcq_questions,
    coding_questions,
    topics,
    skills,
    technologies,
    careers
RESTART IDENTITY CASCADE;

-- ============================================================================
-- 1. CAREERS
-- ============================================================================
INSERT INTO careers (career_name, description, career_type) VALUES
('Full Stack Web Developer', 'Build responsive websites, web apps, and interactive user interfaces.', 'TECH'),
('Java Backend Developer', 'Design scalable APIs, microservices, and backend systems with Java and Spring Boot.', 'TECH'),
('Data & AI Engineer', 'Analyze datasets, build ML pipelines, and work with statistical models in Python.', 'TECH'),
('Mobile App Developer', 'Design and build cross-platform mobile applications for iOS and Android.', 'TECH'),
('Cloud & DevOps Engineer', 'Deploy, containerize, monitor, and scale cloud services and CI/CD pipelines.', 'TECH');

-- ============================================================================
-- 2. TECHNOLOGIES
-- ============================================================================
INSERT INTO technologies (career_id, technology_name)
SELECT c.career_id, t.tech_name
FROM careers c
JOIN (VALUES
    ('Full Stack Web Developer', 'HTML & CSS'),
    ('Full Stack Web Developer', 'JavaScript'),
    ('Full Stack Web Developer', 'React'),
    ('Full Stack Web Developer', 'Node.js'),
    ('Full Stack Web Developer', 'SQL'),
    ('Full Stack Web Developer', 'Git & GitHub'),

    ('Java Backend Developer', 'Core Java'),
    ('Java Backend Developer', 'Spring Boot'),
    ('Java Backend Developer', 'REST APIs'),
    ('Java Backend Developer', 'SQL'),
    ('Java Backend Developer', 'Data Structures & Algorithms'),
    ('Java Backend Developer', 'Git & GitHub'),

    ('Data & AI Engineer', 'Python'),
    ('Data & AI Engineer', 'NumPy & Pandas'),
    ('Data & AI Engineer', 'Machine Learning'),
    ('Data & AI Engineer', 'SQL'),
    ('Data & AI Engineer', 'Statistics'),
    ('Data & AI Engineer', 'Git & GitHub'),

    ('Mobile App Developer', 'JavaScript'),
    ('Mobile App Developer', 'React Native'),
    ('Mobile App Developer', 'Flutter'),
    ('Mobile App Developer', 'REST APIs'),
    ('Mobile App Developer', 'Git & GitHub'),

    ('Cloud & DevOps Engineer', 'Linux'),
    ('Cloud & DevOps Engineer', 'Docker'),
    ('Cloud & DevOps Engineer', 'AWS'),
    ('Cloud & DevOps Engineer', 'Networking'),
    ('Cloud & DevOps Engineer', 'Python')
) AS t(career_name, tech_name)
ON c.career_name = t.career_name;

-- ============================================================================
-- 3. SKILLS (mapped per technology)
-- ============================================================================
INSERT INTO skills (technology_id, skill_name, weightage)
SELECT tech.technology_id, s.skill_name, s.weightage
FROM technologies tech
JOIN careers c ON c.career_id = tech.career_id
JOIN (VALUES
    -- Full Stack Web Developer
    ('Full Stack Web Developer', 'HTML & CSS', 'Semantic HTML & Accessibility', 2),
    ('Full Stack Web Developer', 'HTML & CSS', 'CSS Layout (Flexbox & Grid)', 2),
    ('Full Stack Web Developer', 'JavaScript', 'JS Fundamentals & Closures', 3),
    ('Full Stack Web Developer', 'JavaScript', 'Async JS & Promises', 3),
    ('Full Stack Web Developer', 'React', 'Components & Hooks', 3),
    ('Full Stack Web Developer', 'React', 'State & Rendering Lifecycle', 2),
    ('Full Stack Web Developer', 'Node.js', 'Event Loop & Modules', 2),
    ('Full Stack Web Developer', 'Node.js', 'Express & Middleware', 2),
    ('Full Stack Web Developer', 'SQL', 'SQL Queries & Joins', 3),
    ('Full Stack Web Developer', 'Git & GitHub', 'Branching & Merging', 2),

    -- Java Backend Developer
    ('Java Backend Developer', 'Core Java', 'OOP & Java Type System', 3),
    ('Java Backend Developer', 'Core Java', 'Collections & Streams', 3),
    ('Java Backend Developer', 'Spring Boot', 'IoC, Beans & Configuration', 3),
    ('Java Backend Developer', 'Spring Boot', 'Spring Data JPA & Security', 3),
    ('Java Backend Developer', 'REST APIs', 'HTTP Methods & Status Codes', 2),
    ('Java Backend Developer', 'SQL', 'SQL Queries, Joins & Indexing', 3),
    ('Java Backend Developer', 'Data Structures & Algorithms', 'Arrays, Hashing & Complexity', 3),
    ('Java Backend Developer', 'Data Structures & Algorithms', 'Trees, Graphs & Sorting', 3),
    ('Java Backend Developer', 'Git & GitHub', 'Branching & Merging', 2),

    -- Data & AI Engineer
    ('Data & AI Engineer', 'Python', 'Python Data Structures & Functions', 3),
    ('Data & AI Engineer', 'NumPy & Pandas', 'DataFrames & Vectorization', 3),
    ('Data & AI Engineer', 'Machine Learning', 'Supervised & Unsupervised Models', 3),
    ('Data & AI Engineer', 'SQL', 'SQL Aggregations & Window Functions', 3),
    ('Data & AI Engineer', 'Statistics', 'Probability & Distributions', 2),
    ('Data & AI Engineer', 'Git & GitHub', 'Branching & Merging', 2),

    -- Mobile App Developer
    ('Mobile App Developer', 'JavaScript', 'JS Fundamentals & Closures', 3),
    ('Mobile App Developer', 'React Native', 'Native Components & Navigation', 3),
    ('Mobile App Developer', 'Flutter', 'Widgets & State Management', 3),
    ('Mobile App Developer', 'REST APIs', 'HTTP Methods & Status Codes', 2),
    ('Mobile App Developer', 'Git & GitHub', 'Branching & Merging', 2),

    -- Cloud & DevOps Engineer
    ('Cloud & DevOps Engineer', 'Linux', 'Shell, Permissions & Processes', 3),
    ('Cloud & DevOps Engineer', 'Docker', 'Images, Containers & Volumes', 3),
    ('Cloud & DevOps Engineer', 'AWS', 'Compute, Storage & IAM', 3),
    ('Cloud & DevOps Engineer', 'Networking', 'TCP/IP, DNS & HTTP', 2),
    ('Cloud & DevOps Engineer', 'Python', 'Python Scripting & Automation', 2)
) AS s(career_name, tech_name, skill_name, weightage)
ON c.career_name = s.career_name AND tech.technology_name = s.tech_name;

-- ============================================================================
-- 4. TOPICS
-- ============================================================================
INSERT INTO topics (skill_id, topic_name, description)
SELECT s.skill_id, tp.topic_name, tp.description
FROM skills s
JOIN technologies tech ON tech.technology_id = s.technology_id
JOIN careers c ON c.career_id = tech.career_id
JOIN (VALUES
    ('Full Stack Web Developer', 'HTML & CSS', 'Semantic HTML & Accessibility', 'HTML5 Semantic Tags', 'Using header, main, nav, article, and ARIA attributes'),
    ('Full Stack Web Developer', 'HTML & CSS', 'CSS Layout (Flexbox & Grid)', 'Flexbox & CSS Grid', 'Responsive alignment and grid tracks'),
    ('Full Stack Web Developer', 'JavaScript', 'JS Fundamentals & Closures', 'Scope & Closures', 'Lexical scope, var/let/const, and closures'),
    ('Full Stack Web Developer', 'JavaScript', 'Async JS & Promises', 'Promises & async/await', 'Microtasks, Promise chaining, and error handling'),
    ('Full Stack Web Developer', 'React', 'Components & Hooks', 'useState & useEffect', 'State updates, dependency arrays, and cleanup'),
    ('Full Stack Web Developer', 'React', 'State & Rendering Lifecycle', 'Keys & Reconciliation', 'List keys and avoiding unnecessary re-renders'),
    ('Full Stack Web Developer', 'Node.js', 'Event Loop & Modules', 'Node Event Loop', 'Non-blocking I/O and ESM vs CommonJS'),
    ('Full Stack Web Developer', 'Node.js', 'Express & Middleware', 'Express Routing & Middleware', 'Request pipeline and error middleware'),
    ('Full Stack Web Developer', 'SQL', 'SQL Queries & Joins', 'INNER vs LEFT JOIN & GROUP BY', 'Combining tables and aggregating rows in SQL'),
    ('Full Stack Web Developer', 'Git & GitHub', 'Branching & Merging', 'Git Workflows', 'Branching, rebasing, and resolving conflicts'),

    ('Java Backend Developer', 'Core Java', 'OOP & Java Type System', 'Interfaces, Records & Immutability', 'Java 21 records, sealed types, and polymorphism'),
    ('Java Backend Developer', 'Core Java', 'Collections & Streams', 'Java Streams & Map/Set', 'HashMap internals, equals/hashCode, and Stream API'),
    ('Java Backend Developer', 'Spring Boot', 'IoC, Beans & Configuration', 'Dependency Injection & Beans', 'Constructor injection, scopes, and profiles'),
    ('Java Backend Developer', 'Spring Boot', 'Spring Data JPA & Security', 'JPA & Stateless JWT Security', 'Entity lifecycle, N+1 queries, and SecurityFilterChain'),
    ('Java Backend Developer', 'REST APIs', 'HTTP Methods & Status Codes', 'REST Semantics & Idempotency', 'GET/POST/PUT/PATCH/DELETE and 2xx/4xx/5xx codes'),
    ('Java Backend Developer', 'SQL', 'SQL Queries, Joins & Indexing', 'Joins, Indexes & Constraints', 'B-Tree indexes, foreign keys, and query filtering'),
    ('Java Backend Developer', 'Data Structures & Algorithms', 'Arrays, Hashing & Complexity', 'Time Complexity & Hash Tables', 'Big-O analysis, two pointers, and sliding window'),
    ('Java Backend Developer', 'Data Structures & Algorithms', 'Trees, Graphs & Sorting', 'BFS, DFS & Binary Search', 'Graph traversals and O(log n) search'),
    ('Java Backend Developer', 'Git & GitHub', 'Branching & Merging', 'Git Workflows', 'Branching, rebasing, and resolving conflicts'),

    ('Data & AI Engineer', 'Python', 'Python Data Structures & Functions', 'Lists, Dicts & Comprehensions', 'Mutable vs immutable types and generators'),
    ('Data & AI Engineer', 'NumPy & Pandas', 'DataFrames & Vectorization', 'NumPy Broadcasting & Pandas', 'Filtering, groupby, and vectorized operations'),
    ('Data & AI Engineer', 'Machine Learning', 'Supervised & Unsupervised Models', 'Overfitting, Metrics & Validation', 'Bias-variance tradeoff, precision/recall, cross-validation'),
    ('Data & AI Engineer', 'SQL', 'SQL Aggregations & Window Functions', 'GROUP BY, HAVING & Window Functions', 'Analytical SQL queries with ROW_NUMBER and PARTITION BY'),
    ('Data & AI Engineer', 'Statistics', 'Probability & Distributions', 'Descriptive Stats & Bayes', 'Mean/median/variance and conditional probability'),
    ('Data & AI Engineer', 'Git & GitHub', 'Branching & Merging', 'Git Workflows', 'Branching, rebasing, and resolving conflicts'),

    ('Mobile App Developer', 'JavaScript', 'JS Fundamentals & Closures', 'Scope & Closures', 'Lexical scope, var/let/const, and closures'),
    ('Mobile App Developer', 'React Native', 'Native Components & Navigation', 'RN Core Components', 'FlatList, View, StyleSheet, and navigation stacks'),
    ('Mobile App Developer', 'Flutter', 'Widgets & State Management', 'Stateless vs StatefulWidget', 'Widget tree, BuildContext, and setState'),
    ('Mobile App Developer', 'REST APIs', 'HTTP Methods & Status Codes', 'REST Semantics & Idempotency', 'GET/POST/PUT/PATCH/DELETE and 2xx/4xx/5xx codes'),
    ('Mobile App Developer', 'Git & GitHub', 'Branching & Merging', 'Git Workflows', 'Branching, rebasing, and resolving conflicts'),

    ('Cloud & DevOps Engineer', 'Linux', 'Shell, Permissions & Processes', 'chmod, grep & systemd', 'File permissions, process signals, and piping'),
    ('Cloud & DevOps Engineer', 'Docker', 'Images, Containers & Volumes', 'Dockerfile & Multi-stage Builds', 'COPY vs ADD, layers, volumes, and bridge networks'),
    ('Cloud & DevOps Engineer', 'AWS', 'Compute, Storage & IAM', 'EC2, S3 & IAM Policies', 'Least privilege roles, S3 buckets, and security groups'),
    ('Cloud & DevOps Engineer', 'Networking', 'TCP/IP, DNS & HTTP', 'DNS, TLS & Subnets', 'CIDR, HTTPS handshake, and status codes'),
    ('Cloud & DevOps Engineer', 'Python', 'Python Scripting & Automation', 'Scripting & Subprocess', 'Automating CLI tasks and parsing JSON')
) AS tp(career_name, tech_name, skill_name, topic_name, description)
ON c.career_name = tp.career_name
   AND tech.technology_name = tp.tech_name
   AND s.skill_name = tp.skill_name;

-- ============================================================================
-- 5. STARTER MCQ QUESTIONS (mapped via career + tech + topic)
-- ============================================================================
WITH topic_lookup AS (
    SELECT tp.topic_id, c.career_name, tech.technology_name, tp.topic_name
    FROM topics tp
    JOIN skills s ON s.skill_id = tp.skill_id
    JOIN technologies tech ON tech.technology_id = s.technology_id
    JOIN careers c ON c.career_id = tech.career_id
)
INSERT INTO mcq_questions (topic_id, difficulty, question_text, options, correct_option_id, explanation, points, is_active)
SELECT tl.topic_id, q.difficulty, q.question_text, q.options::jsonb, q.correct_option_id, q.explanation, q.points, true
FROM topic_lookup tl
JOIN (VALUES
    -- JavaScript (Full Stack Web Developer)
    ('Full Stack Web Developer', 'JavaScript', 'Scope & Closures', 'EASY',
     'Which keyword declares a block-scoped variable that cannot be reassigned?',
     '[{"id":"A","text":"var"},{"id":"B","text":"let"},{"id":"C","text":"const"},{"id":"D","text":"static"}]',
     'C', 'const creates a block-scoped binding that cannot be reassigned.', 1),
    ('Full Stack Web Developer', 'JavaScript', 'Scope & Closures', 'MEDIUM',
     'What is a closure in JavaScript?',
     '[{"id":"A","text":"A function bundled with its lexical environment"},{"id":"B","text":"A way to close a browser tab"},{"id":"C","text":"A block that catches runtime errors"},{"id":"D","text":"A method that freezes an object"}]',
     'A', 'A closure allows an inner function to access variables from its outer lexical scope even after the outer function has returned.', 1),
    ('Full Stack Web Developer', 'JavaScript', 'Promises & async/await', 'MEDIUM',
     'In the JavaScript event loop, which queue runs first after the current call stack clears?',
     '[{"id":"A","text":"Macrotask queue (setTimeout)"},{"id":"B","text":"Microtask queue (Promise.then)"},{"id":"C","text":"Animation frame queue"},{"id":"D","text":"I/O polling queue"}]',
     'B', 'Microtasks (such as Promise callbacks) are drained completely before the next macrotask runs.', 1),
    ('Full Stack Web Developer', 'JavaScript', 'Promises & async/await', 'EASY',
     'What does an async function always return?',
     '[{"id":"A","text":"Undefined"},{"id":"B","text":"A Promise"},{"id":"C","text":"A synchronous value"},{"id":"D","text":"An iterator"}]',
     'B', 'Every async function wraps its return value (or thrown error) in a Promise.', 1),

    -- React (Full Stack Web Developer)
    ('Full Stack Web Developer', 'React', 'useState & useEffect', 'EASY',
     'What happens when you pass an empty dependency array [] to useEffect?',
     '[{"id":"A","text":"It runs on every render"},{"id":"B","text":"It runs only once after the initial mount"},{"id":"C","text":"It never runs"},{"id":"D","text":"It throws a syntax error"}]',
     'B', 'An empty dependency array tells React the effect has no dependencies, so it runs once on mount and cleans up on unmount.', 1),
    ('Full Stack Web Developer', 'React', 'Keys & Reconciliation', 'MEDIUM',
     'Why should you avoid using array index as a React list key when items can be reordered or deleted?',
     '[{"id":"A","text":"Indexes are not valid strings"},{"id":"B","text":"React can mix up component state and DOM nodes when order changes"},{"id":"C","text":"It causes an infinite render loop"},{"id":"D","text":"It disables CSS styling"}]',
     'B', 'React uses keys to match elements across renders; shifting indexes misaligns state with items.', 1),

    -- HTML & CSS (Full Stack Web Developer)
    ('Full Stack Web Developer', 'HTML & CSS', 'HTML5 Semantic Tags', 'EASY',
     'Which HTML5 element is most appropriate for self-contained content such as a blog post or news card?',
     '[{"id":"A","text":"<div>"},{"id":"B","text":"<span>"},{"id":"C","text":"<article>"},{"id":"D","text":"<b>"}]',
     'C', '<article> represents an independent, self-contained composition.', 1),
    ('Full Stack Web Developer', 'HTML & CSS', 'Flexbox & CSS Grid', 'EASY',
     'Which CSS property aligns flex items along the main axis?',
     '[{"id":"A","text":"align-items"},{"id":"B","text":"justify-content"},{"id":"C","text":"grid-template-columns"},{"id":"D","text":"float"}]',
     'B', 'justify-content controls alignment along the flex main axis.', 1),

    -- Node.js (Full Stack Web Developer)
    ('Full Stack Web Developer', 'Node.js', 'Express Routing & Middleware', 'MEDIUM',
     'In Express, what is the purpose of calling next() inside a middleware function?',
     '[{"id":"A","text":"Terminate the Node process"},{"id":"B","text":"Pass control to the next matching middleware or route handler"},{"id":"C","text":"Send a 404 response automatically"},{"id":"D","text":"Restart the HTTP server"}]',
     'B', 'Calling next() passes control to the subsequent middleware in the stack.', 1),

    -- Core Java (Java Backend Developer)
    ('Java Backend Developer', 'Core Java', 'Interfaces, Records & Immutability', 'EASY',
     'Which statement is true about a Java 21 record?',
     '[{"id":"A","text":"Records can extend any abstract class"},{"id":"B","text":"Record fields are implicitly private and final"},{"id":"C","text":"Records must have mutable setters"},{"id":"D","text":"Records cannot implement interfaces"}]',
     'B', 'Java records are shallowly immutable data carriers whose components are private and final.', 1),
    ('Java Backend Developer', 'Core Java', 'Java Streams & Map/Set', 'MEDIUM',
     'What contract must be preserved when overriding equals() in a class used as a HashMap key?',
     '[{"id":"A","text":"toString() must return JSON"},{"id":"B","text":"Equal objects must return the same hashCode()"},{"id":"C","text":"compareTo() must return 1"},{"id":"D","text":"The class must be Serializable"}]',
     'B', 'HashMap relies on hashCode() to locate buckets; equal objects must have identical hash codes.', 1),

    -- Spring Boot (Java Backend Developer)
    ('Java Backend Developer', 'Spring Boot', 'Dependency Injection & Beans', 'EASY',
     'Why is constructor injection recommended over field injection (@Autowired on fields) in Spring?',
     '[{"id":"A","text":"It skips Spring IoC container"},{"id":"B","text":"It supports immutable final fields and easy unit testing without reflection"},{"id":"C","text":"It makes beans prototype-scoped"},{"id":"D","text":"It disables circular dependency checks"}]',
     'B', 'Constructor injection allows final dependencies, explicit contracts, and plain JUnit instantiation.', 1),
    ('Java Backend Developer', 'Spring Boot', 'JPA & Stateless JWT Security', 'MEDIUM',
     'Which SessionCreationPolicy is used in Spring Security for stateless JWT APIs?',
     '[{"id":"A","text":"ALWAYS"},{"id":"B","text":"IF_REQUIRED"},{"id":"C","text":"STATELESS"},{"id":"D","text":"NEVER_CHECK"}]',
     'C', 'SessionCreationPolicy.STATELESS ensures Spring Security never creates or uses an HttpSession.', 1),

    -- REST APIs (Java Backend Developer)
    ('Java Backend Developer', 'REST APIs', 'REST Semantics & Idempotency', 'EASY',
     'Which HTTP status code is most appropriate when a client attempts to register with an already-used email?',
     '[{"id":"A","text":"200 OK"},{"id":"B","text":"401 Unauthorized"},{"id":"C","text":"403 Forbidden"},{"id":"D","text":"409 Conflict"}]',
     'D', '409 Conflict indicates the request conflicts with the current state of the target resource.', 1),

    -- DSA (Java Backend Developer)
    ('Java Backend Developer', 'Data Structures & Algorithms', 'Time Complexity & Hash Tables', 'EASY',
     'What is the average time complexity of lookup in a hash table with a good hash function?',
     '[{"id":"A","text":"O(1)"},{"id":"B","text":"O(log n)"},{"id":"C","text":"O(n)"},{"id":"D","text":"O(n log n)"}]',
     'A', 'Hash tables provide O(1) average-case lookup.', 1),
    ('Java Backend Developer', 'Data Structures & Algorithms', 'BFS, DFS & Binary Search', 'MEDIUM',
     'Which traversal finds the shortest path in an unweighted graph?',
     '[{"id":"A","text":"Depth-First Search (DFS)"},{"id":"B","text":"Breadth-First Search (BFS)"},{"id":"C","text":"Post-order traversal"},{"id":"D","text":"Topological sort"}]',
     'B', 'BFS explores nodes layer by layer, guaranteeing the shortest path in unweighted graphs.', 1),

    -- Python (Data & AI Engineer)
    ('Data & AI Engineer', 'Python', 'Lists, Dicts & Comprehensions', 'EASY',
     'Which Python built-in collection is immutable?',
     '[{"id":"A","text":"list"},{"id":"B","text":"dict"},{"id":"C","text":"set"},{"id":"D","text":"tuple"}]',
     'D', 'Tuples cannot be modified in place after creation.', 1),
    ('Data & AI Engineer', 'Machine Learning', 'Overfitting, Metrics & Validation', 'MEDIUM',
     'A model achieves 99% accuracy on training data but 62% on validation data. What is happening?',
     '[{"id":"A","text":"Underfitting"},{"id":"B","text":"Overfitting"},{"id":"C","text":"Data normalization"},{"id":"D","text":"Gradient explosion"}]',
     'B', 'High training accuracy paired with poor validation performance indicates overfitting.', 1),

    -- Docker & Linux (Cloud & DevOps Engineer)
    ('Cloud & DevOps Engineer', 'Docker', 'Dockerfile & Multi-stage Builds', 'MEDIUM',
     'Why are multi-stage Docker builds commonly used for Java or Go applications?',
     '[{"id":"A","text":"To run multiple databases inside one container"},{"id":"B","text":"To exclude build tools from the final runtime image and reduce image size"},{"id":"C","text":"To bypass the Linux kernel"},{"id":"D","text":"To disable port mapping"}]',
     'B', 'Multi-stage builds copy only the compiled artifact into a minimal runtime image.', 1),
    ('Cloud & DevOps Engineer', 'Linux', 'chmod, grep & systemd', 'EASY',
     'What does chmod 755 script.sh grant to the file owner?',
     '[{"id":"A","text":"Read only"},{"id":"B","text":"Read and write only"},{"id":"C","text":"Read, write, and execute"},{"id":"D","text":"Execute only"}]',
     'C', '7 in octal (4+2+1) grants read, write, and execute permissions to the owner.', 1),

    -- SQL (MCQ-only)
    ('Full Stack Web Developer', 'SQL', 'INNER vs LEFT JOIN & GROUP BY', 'EASY',
     'Which SQL clause filters groups after GROUP BY aggregation?',
     '[{"id":"A","text":"WHERE"},{"id":"B","text":"HAVING"},{"id":"C","text":"ORDER BY"},{"id":"D","text":"DISTINCT"}]',
     'B', 'WHERE filters rows before grouping; HAVING filters aggregated groups.', 1),
    ('Java Backend Developer', 'SQL', 'Joins, Indexes & Constraints', 'MEDIUM',
     'What does a LEFT JOIN return when a row in the left table has no match in the right table?',
     '[{"id":"A","text":"The left row is excluded"},{"id":"B","text":"The left row is returned with NULLs for right table columns"},{"id":"C","text":"An error is thrown"},{"id":"D","text":"A duplicate row is inserted"}]',
     'B', 'LEFT JOIN preserves all rows from the left table and fills unmatched right columns with NULL.', 1),
    ('Data & AI Engineer', 'SQL', 'GROUP BY, HAVING & Window Functions', 'MEDIUM',
     'Which SQL keyword defines how rows are grouped for a window function like ROW_NUMBER()?',
     '[{"id":"A","text":"GROUP BY"},{"id":"B","text":"PARTITION BY"},{"id":"C","text":"HAVING"},{"id":"D","text":"JOIN ON"}]',
     'B', 'PARTITION BY splits the result set into partitions for window functions without collapsing rows.', 1),

    -- Git & GitHub (Full Stack Web Developer)
    ('Full Stack Web Developer', 'Git & GitHub', 'Git Workflows', 'EASY',
     'Which Git command creates and switches to a new branch named feat/auth?',
     '[{"id":"A","text":"git branch feat/auth"},{"id":"B","text":"git checkout -b feat/auth"},{"id":"C","text":"git merge feat/auth"},{"id":"D","text":"git pull feat/auth"}]',
     'B', 'git checkout -b (or git switch -c) creates the branch and checks it out.', 1)
) AS q(career_name, tech_name, topic_name, difficulty, question_text, options, correct_option_id, explanation, points)
ON tl.career_name = q.career_name
   AND tl.technology_name = q.tech_name
   AND tl.topic_name = q.topic_name;

COMMIT;
