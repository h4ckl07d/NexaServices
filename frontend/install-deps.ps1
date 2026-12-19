# Install missing frontend dependencies
$env:Path = "C:\Program Files\nodejs;$env:Path"

Write-Host "Installing lucide-react..."
npm.cmd install lucide-react

Write-Host "Installing dev dependencies..."
npm.cmd install --save-dev tailwindcss postcss autoprefixer @tailwindcss/forms vitest jsdom @testing-library/react @testing-library/jest-dom @testing-library/user-event

Write-Host "Dependencies installed successfully!"
