import { useState } from 'react';
import { MessageSquare, Send, X } from 'lucide-react';
import api from '../services/api';

const QUICK_QUESTIONS = [
  'Where is my ticket?',
  'How can I cancel my booking?',
  'Is my payment successful?',
  'When will I receive my refund?',
];

export default function ChatbotWidget() {
  const [open, setOpen] = useState(false);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [messages, setMessages] = useState([
    { from: 'bot', text: 'Hi! I am PassMaster Support AI. Ask me about your tickets, payments, cancellations, or refunds.' },
  ]);

  const sendMessage = async (text) => {
    const query = (text || input).trim();
    if (!query) return;
    setMessages((prev) => [...prev, { from: 'user', text: query }]);
    setInput('');
    setLoading(true);
    try {
      const res = await api.post('/chatbot/ask', { message: query });
      setMessages((prev) => [...prev, { from: 'bot', text: res.data.reply }]);
    } catch {
      setMessages((prev) => [...prev, { from: 'bot', text: 'Support is temporarily unavailable. Check My Bookings for ticket details.' }]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed bottom-3 right-3 sm:bottom-5 sm:right-5 z-40">
      {open ? (
        <div className="fixed bottom-3 left-3 right-3 sm:static sm:w-96 max-h-[82dvh] rounded-lg border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 shadow-xl overflow-hidden flex flex-col">
          <div className="bg-brown-900 text-silver-100 px-4 py-3 flex items-center justify-between border-b border-charcoal-700 shrink-0">
            <span className="font-bold text-sm text-yellow-400">PassMaster Support Bot</span>
            <button onClick={() => setOpen(false)} aria-label="Close Support" className="p-1"><X className="w-4 h-4" /></button>
          </div>

          <div className="p-3 h-56 sm:h-72 overflow-y-auto space-y-2.5 text-xs">
            {messages.map((m, idx) => (
              <div
                key={idx}
                className={`p-2.5 rounded max-w-[85%] ${
                  m.from === 'user'
                    ? 'ml-auto bg-yellow-500 text-charcoal-950 font-medium'
                    : 'bg-silver-100 dark:bg-charcoal-800 text-charcoal-900 dark:text-silver-200'
                }`}
              >
                {m.text}
              </div>
            ))}
            {loading && <p className="text-silver-500 text-[11px]">Typing...</p>}
          </div>

          <div className="px-3 pb-2 flex flex-wrap gap-1.5">
            {QUICK_QUESTIONS.map((q) => (
              <button
                key={q}
                onClick={() => sendMessage(q)}
                className="text-[11px] px-2 py-1 rounded border border-silver-300 dark:border-charcoal-700 hover:border-yellow-500 text-left"
              >
                {q}
              </button>
            ))}
          </div>

          <form
            onSubmit={(e) => { e.preventDefault(); sendMessage(); }}
            className="p-2.5 border-t border-silver-200 dark:border-charcoal-800 flex gap-2"
          >
            <input
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Ask a question..."
              className="flex-1 text-xs px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 focus:outline-none"
            />
            <button type="submit" className="px-3 py-2 rounded bg-yellow-500 text-charcoal-950 font-bold">
              <Send className="w-3.5 h-3.5" />
            </button>
          </form>
        </div>
      ) : (
        <button
          onClick={() => setOpen(true)}
          className="px-4 py-3 rounded-full bg-brown-800 border border-yellow-500 text-yellow-400 font-bold text-xs shadow-lg flex items-center gap-2 hover:bg-brown-700"
        >
          <MessageSquare className="w-4 h-4" />
          <span>Support Chat</span>
        </button>
      )}
    </div>
  );
}

