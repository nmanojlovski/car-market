import {defineConfig} from 'vite';
import react from '@vitejs/plugin-react';

// `npm run build` writes the finished page into Spring Boot's static folder, so the backend serves it
// (Maven runs this build for you). `npm run dev` serves the page on http://localhost:5173 with instant
// reload while you edit, and passes /api calls through to the backend running on port 8080.
export default defineConfig({
    plugins: [react()],
    build: {
        outDir: '../src/main/resources/static',
        emptyOutDir: true,
    },
    server: {
        proxy: {
            '/api': 'http://localhost:8080',
        },
    },
});
