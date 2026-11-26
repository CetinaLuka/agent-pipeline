// Lint za frontend. Poleg splošnih pravil vsebuje pravila iz AGENTS.md,
// da jih cevovod preveri, namesto da bi se zanašali, da jih agent prebere.
import js from '@eslint/js';
import globals from 'globals';
import reactHooks from 'eslint-plugin-react-hooks';
import tseslint from 'typescript-eslint';

export default tseslint.config(
  { ignores: ['dist', 'node_modules'] },
  {
    files: ['src/**/*.{ts,tsx}'],
    extends: [js.configs.recommended, ...tseslint.configs.recommended],
    languageOptions: { ecmaVersion: 2022, globals: globals.browser },
    plugins: { 'react-hooks': reactHooks },
    rules: {
      'react-hooks/rules-of-hooks': 'error',
      'react-hooks/exhaustive-deps': 'error',
      'no-console': 'error',
      // AGENTS.md › Konvencije: vsi klici API gredo prek src/api.ts
      'no-restricted-globals': [
        'error',
        { name: 'fetch', message: 'Klice API izvajaj samo prek src/api.ts (AGENTS.md › Konvencije).' },
      ],
    },
  },
  {
    files: ['src/api.ts'],
    rules: { 'no-restricted-globals': 'off' },
  },
);
