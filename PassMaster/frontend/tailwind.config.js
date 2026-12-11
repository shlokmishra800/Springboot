/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        charcoal: {
          950: '#141312',
          900: '#1C1A18',
          800: '#272421',
          700: '#36312D',
        },
        brown: {
          900: '#2E2018',
          800: '#422D21',
          700: '#5C4033',
          600: '#785543',
        },
        silver: {
          100: '#F4F4F5',
          200: '#E4E4E7',
          300: '#D4D4D8',
          400: '#A1A1AA',
          500: '#71717A',
        },
      },
    },
  },
  plugins: [],
};

