import { chromium } from 'playwright';
import { mkdirSync } from 'fs';

mkdirSync('./screenshots', { recursive: true });

const browser = await chromium.launch({ headless: true });
const page = await browser.newPage();
await page.setViewportSize({ width: 1280, height: 800 });

// Login page (default redirect)
await page.goto('http://localhost:3000/login', { waitUntil: 'networkidle' });
await page.screenshot({ path: './screenshots/login.png', fullPage: true });
console.log('Captured: login.png');

// Register page
await page.goto('http://localhost:3000/register', { waitUntil: 'networkidle' });
await page.screenshot({ path: './screenshots/register.png', fullPage: true });
console.log('Captured: register.png');

// Dashboard page
await page.goto('http://localhost:3000/dashboard', { waitUntil: 'networkidle' });
await page.screenshot({ path: './screenshots/dashboard.png', fullPage: true });
console.log('Captured: dashboard.png');

await browser.close();
console.log('Done.');
