// Centralized mock data structured so each page can easily swap to backend API responses later.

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
      { id: 2, title: 'Skill Gap Analysis', status: 'Completed', state: 'done' },
      { id: 3, title: 'Personalized Roadmap', status: 'In progress', state: 'active' },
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
