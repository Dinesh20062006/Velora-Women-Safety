import React, { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { Send, ShieldAlert } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { chatService } from '../services/chatService';

const QUICK_PROMPTS = [
  'How do I trigger an emergency SOS alert?',
  'How do I report a broken streetlight?',
  'What safety tips should I follow when commuting late?',
  'How does the Safe Route Finder calculate risk?',
];

export default function ChatbotPage() {
  const { user } = useAuth();
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const chatEndRef = useRef(null);

  useEffect(() => {
    if (!user?.phone) return;
    chatService
      .history(user.phone)
      .then((res) => setMessages(res || []))
      .catch(() => {});
  }, [user?.phone]);

  useEffect(() => {
    chatEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading]);

  const sendMessage = async (textOverride = null) => {
    const text = (textOverride ?? input).trim();
    if (!text || loading) return;
    if (!textOverride) setInput('');
    setError('');
    setLoading(true);
    try {
      const res = await chatService.send({ message: text, phone: user?.phone });
      setMessages((prev) => [
        ...prev,
        { id: `u-${Date.now()}`, sender: 'USER', content: text },
        { id: `b-${Date.now()}`, sender: 'ASSISTANT', content: res.reply, provider: res.provider },
      ]);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <section className="card">
      <div className="card-header">
        <div>
          <h2>Velora AI Safety Assistant</h2>
          <p className="muted" style={{ margin: 0 }}>
            Guidance for personal safety preparedness and Velora features.
          </p>
        </div>
        <Link to="/sos" className="btn btn-danger btn-sm">
          <ShieldAlert size={14} /> Quick SOS
        </Link>
      </div>

      <div className="notice notice-warn" style={{ marginBottom: 14 }}>
        In an active emergency, do not wait for chatbot replies — use the SOS Center or call 112 / 911 immediately.
      </div>

      <div className="row-actions" style={{ marginBottom: 12 }}>
        {QUICK_PROMPTS.map((q) => (
          <button key={q} type="button" className="btn btn-outline btn-sm" disabled={loading} onClick={() => sendMessage(q)}>
            {q}
          </button>
        ))}
      </div>

      {error && <div className="notice notice-danger" style={{ marginBottom: 12 }}>{error}</div>}

      <div className="chat-window">
        {messages.length === 0 ? (
          <p className="muted">Ask a question about personal safety or how to use Velora.</p>
        ) : (
          messages.map((m) => (
            <div key={m.id} className={`chat-bubble ${m.sender === 'USER' ? 'chat-user' : 'chat-bot'}`}>
              <div>{m.content}</div>
              {m.provider && <small className="muted" style={{ fontSize: 11 }}>Provider: {m.provider}</small>}
            </div>
          ))
        )}
        <div ref={chatEndRef} />
      </div>

      <div className="row-actions" style={{ marginTop: 12 }}>
        <input
          style={{ flex: 1 }}
          value={input}
          onChange={(e) => setInput(e.target.value)}
          onKeyDown={(e) => e.key === 'Enter' && sendMessage()}
          placeholder="Ask Velora AI..."
        />
        <button type="button" className="btn btn-primary" disabled={loading} onClick={() => sendMessage()}>
          <Send size={15} /> {loading ? 'Thinking...' : 'Send'}
        </button>
      </div>
    </section>
  );
}
