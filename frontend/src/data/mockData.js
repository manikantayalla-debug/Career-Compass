// Sample data for each page. Later, replace these with data fetched from your Spring Boot backend.

export const studentDashboardData = {
  studentName: 'Student',
  stats: [
    {
      id: 'selected-career',
      label: 'Selected Career',
      value: 'Web Developer',
      caption: 'Your chosen career path',
      icon: 'stat-career',
      isMediumValue: true,
    },
    {
      id: 'assessment-status',
      label: 'Assessment Status',
      value: 'Completed',
      caption: 'Skill assessment submitted',
      icon: 'stat-assessment',
    },
    {
      id: 'skills-to-improve',
      label: 'Skills to Improve',
      value: '4 skills',
      caption: 'JavaScript, React, SQL, Git',
      icon: 'stat-skills',
    },
    {
      id: 'roadmap-progress',
      label: 'Roadmap Progress',
      value: '35%',
      caption: 'Keep building your skills',
      icon: 'stat-roadmap',
      progress: 35,
    },
  ],
  journey: {
    subtitle: 'Your next step: follow your personalized learning roadmap.',
    summary: '2 of 4 stages complete',
    stages: [
      { id: 1, title: 'Skill Assessment', status: 'Completed', state: 'done' },
      {
        id: 2,
        title: 'Skill Gap Analysis',
        status: 'Completed',
        state: 'done',
      },
      {
        id: 3,
        title: 'Personalized Roadmap',
        status: 'In progress',
        state: 'active',
      },
      { id: 4, title: 'Reassessment', status: 'Pending', state: 'pending' },
    ],
  },
  recommendedLearning: [
    {
      id: 'js',
      title: 'JavaScript Fundamentals',
      description: 'Learn variables, functions and DOM.',
      icon: 'topic-js',
    },
    {
      id: 'react',
      title: 'React Basics',
      description: 'Build interfaces with components.',
      icon: 'topic-react',
    },
    {
      id: 'sql',
      title: 'SQL for Beginners',
      description: 'Query and filter data with SQL.',
      icon: 'topic-sql',
    },
    {
      id: 'git',
      title: 'Git & GitHub',
      description: 'Track changes and collaborate.',
      icon: 'topic-git',
    },
  ],
}

export const careerSelectionData = {
  careers: [
    {
      id: 'web-developer',
      name: 'Web Developer',
      category: 'Software Engineering',
      description:
        'Build responsive websites, web apps, and interactive user interfaces.',
      technologies: [
        'HTML & CSS',
        'JavaScript',
        'React',
        'SQL',
        'Git & GitHub',
      ],
    },
    {
      id: 'data-analyst',
      name: 'Data Analyst',
      category: 'Data & Analytics',
      description:
        'Analyze datasets, write SQL queries, and create clear visual reports.',
      technologies: ['Python', 'SQL', 'Excel', 'Power BI', 'Statistics'],
    },
    {
      id: 'mobile-developer',
      name: 'Mobile App Developer',
      category: 'Software Engineering',
      description:
        'Design and build cross-platform mobile applications for iOS and Android.',
      technologies: [
        'JavaScript',
        'React Native',
        'Flutter',
        'REST APIs',
        'Git',
      ],
    },
    {
      id: 'cloud-engineer',
      name: 'Cloud Engineer',
      category: 'Infrastructure',
      description:
        'Deploy, monitor, and scale cloud services and CI/CD pipelines.',
      technologies: ['Linux', 'Docker', 'AWS', 'Networking', 'Python'],
    },
  ],
}

export const baselineMcqData = {
  title: 'Baseline MCQ Assessment',
  subtitle:
    'Answer the questions below to understand your current skill level.',
  timeRemaining: '45:00',
  durationLabel: '20 questions  •  45 minutes',
  totalQuestions: 20,
  questions: [
    {
      id: 1,
      category: 'Programming',
      question:
        'Question 1: Which keyword is used to define a function in Python?',
      options: ['A. function', 'B. def', 'C. fun', 'D. define'],
    },
    {
      id: 2,
      category: 'Web Basics',
      question: 'Question 2: Which HTML tag is used to create a hyperlink?',
      options: ['A. <link>', 'B. <a>', 'C. <href>', 'D. <url>'],
    },
    {
      id: 3,
      category: 'JavaScript',
      question:
        'Question 3: Which method converts a JSON string into a JavaScript object?',
      options: [
        'A. JSON.stringify()',
        'B. JSON.parse()',
        'C. JSON.convert()',
        'D. JSON.object()',
      ],
    },
    {
      id: 4,
      category: 'Databases',
      question:
        'Question 4: Which SQL clause is used to filter rows returned by a SELECT query?',
      options: ['A. ORDER BY', 'B. GROUP BY', 'C. WHERE', 'D. HAVING'],
    },
  ],
}

export const codingAssessmentData = {
  title: 'Coding Assessment',
  questionLabel: 'Question 1 of 5',
  timeRemaining: '35:00',
  problem: {
    title: 'Problem: Check Even or Odd',
    description:
      'Write a Python program to check whether a given number is even or odd.',
    input: 'A single integer.',
    output: 'Print "Even" if the number is even, otherwise print "Odd".',
    sampleInput: '8',
    sampleOutput: 'Even',
    constraints: '1 ≤ N ≤ 10000',
    starterCode: '# Write here\n',
  },
}
