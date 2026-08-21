let currentOperation = 'summarize';

document.addEventListener('DOMContentLoaded', () => {
    // Load saved notes
    chrome.storage.local.get(['researchNotes'], (result) => {
        if (result.researchNotes) {
            document.getElementById('notes').value = result.researchNotes;
        }
    });

    // Operation mode selectors
    const modeBtns = document.querySelectorAll('.mode-btn');
    modeBtns.forEach(btn => {
        btn.addEventListener('click', (e) => {
            modeBtns.forEach(b => b.classList.remove('active'));
            const targetBtn = e.currentTarget;
            targetBtn.classList.add('active');
            currentOperation = targetBtn.dataset.op;
            updateButtonLabel();
        });
    });

    // Main action button
    document.getElementById('processBtn').addEventListener('click', runAiProcess);
    
    // Save notes button
    document.getElementById('saveNotesBtn').addEventListener('click', saveNotes);

    // Copy result button
    document.getElementById('copyBtn').addEventListener('click', copyResults);
});

function updateButtonLabel() {
    const btnText = document.getElementById('btnText');
    const labels = {
        summarize: '✨ Summarize Screen / Selection',
        analyze: '🔍 Analyze Key Insights',
        suggest: '💡 Suggest Related Topics',
        translate: '🌐 Translate Page / Selection'
    };
    btnText.textContent = labels[currentOperation] || '✨ Run AI Process';
}

async function runAiProcess() {
    const spinner = document.getElementById('spinner');
    const processBtn = document.getElementById('processBtn');
    const resultsContainer = document.getElementById('results');
    const copyBtn = document.getElementById('copyBtn');

    updateStatusBadge('Processing...', 'loading');
    processBtn.disabled = true;
    spinner.classList.remove('hidden');
    copyBtn.classList.add('hidden');

    try {
        // Query active tab in the main browser window (lastFocusedWindow is key for side panels!)
        const [tab] = await chrome.tabs.query({ active: true, lastFocusedWindow: true });

        if (!tab || !tab.id) {
            throw new Error("Unable to identify the active browser tab.");
        }

        // Check for restricted URLs (chrome://, edge://, about:, extension store)
        if (isRestrictedUrl(tab.url)) {
            showError("Cannot extract text from restricted browser pages (e.g., chrome://, New Tab, or Extension Store). Please switch to a web page.");
            return;
        }

        // Execute script on tab to extract selected text or fallback to visible body text
        const scriptResults = await chrome.scripting.executeScript({
            target: { tabId: tab.id },
            func: extractTextFromDOM
        });

        if (!scriptResults || !scriptResults[0] || !scriptResults[0].result) {
            showError("Could not read content from the page.");
            return;
        }

        const { text, source } = scriptResults[0].result;

        if (!text || text.trim().length === 0) {
            showError("No text found on the page to process. Try highlighting specific text.");
            return;
        }

        updateStatusBadge(`AI Working (${source === 'selection' ? 'Selected Text' : 'Full Page'})...`, 'loading');

        // Fetch response from Spring Boot backend
        const response = await fetch('http://localhost:8080/api/research/process', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                content: text,
                operation: currentOperation
            })
        });

        if (!response.ok) {
            throw new Error(`Backend Error (${response.status}): ${response.statusText}`);
        }

        const data = await response.text();
        showSuccessResult(data);
        updateStatusBadge('Ready', 'success');

    } catch (error) {
        console.error("AI Assistant Error:", error);
        if (error.message.includes('Failed to fetch') || error.message.includes('NetworkError')) {
            showError("Unable to connect to AI Assistant backend at http://localhost:8080. Please check if your Spring Boot server is running.");
        } else {
            showError("Error: " + error.message);
        }
        updateStatusBadge('Error', 'error');
    } finally {
        processBtn.disabled = false;
        spinner.classList.add('hidden');
    }
}

// Injected into the active tab to retrieve selected or full body text
function extractTextFromDOM() {
    const selection = window.getSelection().toString().trim();
    if (selection.length > 0) {
        return { text: selection, source: 'selection' };
    }

    let bodyText = document.body ? document.body.innerText : '';
    bodyText = bodyText.replace(/\s+/g, ' ').trim();

    // Cap at 15,000 chars for API efficiency
    if (bodyText.length > 15000) {
        bodyText = bodyText.substring(0, 15000);
    }

    return { text: bodyText, source: 'page' };
}

function isRestrictedUrl(url) {
    if (!url) return false;
    const restrictedPrefixes = ['chrome://', 'chrome-extension://', 'edge://', 'about:', 'https://chrome.google.com/webstore'];
    return restrictedPrefixes.some(prefix => url.startsWith(prefix));
}

function showSuccessResult(content) {
    const resultsContainer = document.getElementById('results');
    const copyBtn = document.getElementById('copyBtn');

    // Format content with bullet points and paragraphs
    let formatted = content
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/\n\n/g, '<br><br>')
        .replace(/\n/g, '<br>')
        .replace(/• (.*?)(<br>|$)/g, '<b>•</b> $1$2');

    resultsContainer.innerHTML = `<div class="result-content">${formatted}</div>`;
    copyBtn.classList.remove('hidden');
}

function showError(message) {
    const resultsContainer = document.getElementById('results');
    resultsContainer.innerHTML = `<div class="error-message">⚠️ ${message}</div>`;
}

function updateStatusBadge(text, type = 'ready') {
    const badge = document.getElementById('statusBadge');
    badge.textContent = text;
    badge.className = 'status-badge';
    if (type === 'loading') badge.classList.add('loading');
    if (type === 'error') badge.classList.add('error');
}

function saveNotes() {
    const notes = document.getElementById('notes').value;
    const saveStatus = document.getElementById('saveStatus');

    chrome.storage.local.set({ 'researchNotes': notes }, () => {
        saveStatus.textContent = 'Saved!';
        setTimeout(() => {
            saveStatus.textContent = '';
        }, 2000);
    });
}

function copyResults() {
    const resultsContainer = document.getElementById('results');
    const textToCopy = resultsContainer.innerText;

    navigator.clipboard.writeText(textToCopy).then(() => {
        const copyBtn = document.getElementById('copyBtn');
        const originalText = copyBtn.textContent;
        copyBtn.textContent = '✅';
        setTimeout(() => {
            copyBtn.textContent = originalText;
        }, 1500);
    });
}
