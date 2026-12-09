"use client";

import { CheckCircle2, Send } from "lucide-react";
import { useState } from "react";
import { Button } from "@/components/ui/Button";
import { Input, Select, Textarea } from "@/components/ui/FormFields";
import { useToast } from "@/components/ui/ToastProvider";
import { ApiError } from "@/lib/api/http-client";
import { submitPublicInquiry } from "@/lib/api/public-mutations";
import type { InquiryType } from "@/types";

const INQUIRY_TYPES: Array<{ value: InquiryType; label: string }> = [
  { value: "FULL_TIME", label: "Full-Time Role" },
  { value: "FREELANCE", label: "Freelance / Consulting" },
  { value: "COLLABORATION", label: "Project Collaboration" },
  { value: "INTERNSHIP", label: "Internship" },
  { value: "GENERAL", label: "General Inquiry" },
];

export function ContactForm() {
  const { toast } = useToast();
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [company, setCompany] = useState("");
  const [inquiryType, setInquiryType] = useState<InquiryType>("FULL_TIME");
  const [subject, setSubject] = useState("");
  const [message, setMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [submittedMessage, setSubmittedMessage] = useState<string | null>(null);
  const [errorBanner, setErrorBanner] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setErrorBanner(null);
    setFieldErrors({});

    const nextErrors: Record<string, string> = {};
    if (!name.trim()) nextErrors.name = "Name is required.";
    if (!email.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      nextErrors.email = "Please enter a valid email address.";
    }
    if (!subject.trim()) nextErrors.subject = "Subject is required.";
    if (!message.trim() || message.trim().length < 10) {
      nextErrors.message = "Please include a message (at least 10 characters).";
    }
    if (Object.keys(nextErrors).length > 0) {
      setFieldErrors(nextErrors);
      return;
    }

    setSubmitting(true);
    try {
      const result = await submitPublicInquiry({
        name: name.trim(),
        email: email.trim(),
        company: company.trim() || null,
        inquiryType,
        subject: subject.trim(),
        message: message.trim(),
      });
      setSubmittedMessage(
        result.message || "Thank you! Your inquiry has been received.",
      );
      setName("");
      setEmail("");
      setCompany("");
      setSubject("");
      setMessage("");
      toast({
        title: "Inquiry sent",
        description: "Your message was delivered successfully.",
        variant: "success",
      });
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.fieldErrors) setFieldErrors(err.fieldErrors);
        setErrorBanner(
          err.status === 429
            ? "Too many inquiries submitted recently. Please wait a moment and try again."
            : err.detail || "Unable to send your message. Please check your inputs.",
        );
      } else {
        setErrorBanner("Network error while sending your inquiry. Please try again.");
      }
      toast({
        title: "Submission failed",
        description: "Please review the form and try again.",
        variant: "error",
      });
    } finally {
      setSubmitting(false);
    }
  }

  if (submittedMessage) {
    return (
      <div className="rounded-2xl border border-emerald-500/30 bg-emerald-500/5 p-8 text-center">
        <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-emerald-500/15 text-emerald-600 dark:text-emerald-400">
          <CheckCircle2 className="h-6 w-6" aria-hidden="true" />
        </div>
        <h3 className="text-lg font-bold text-[var(--text-primary)]">Message Received</h3>
        <p className="mt-2 text-sm text-[var(--text-secondary)]">{submittedMessage}</p>
        <Button
          variant="outline"
          size="sm"
          className="mt-6"
          onClick={() => setSubmittedMessage(null)}
        >
          Send another message
        </Button>
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="space-y-5">
      {errorBanner ? (
        <div
          role="alert"
          className="rounded-xl border border-rose-500/30 bg-rose-500/10 px-4 py-3 text-sm text-rose-700 dark:text-rose-300"
        >
          {errorBanner}
        </div>
      ) : null}

      <div className="grid gap-4 sm:grid-cols-2">
        <Input
          id="inquiry-name"
          label="Full Name"
          required
          placeholder="Jane Doe"
          value={name}
          onChange={(e) => setName(e.target.value)}
          error={fieldErrors.name}
        />
        <Input
          id="inquiry-email"
          label="Email Address"
          type="email"
          required
          placeholder="jane@company.com"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          error={fieldErrors.email}
        />
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <Input
          id="inquiry-company"
          label="Company / Organization"
          placeholder="Optional"
          value={company}
          onChange={(e) => setCompany(e.target.value)}
          error={fieldErrors.company}
        />
        <Select
          id="inquiry-type"
          label="Inquiry Type"
          required
          value={inquiryType}
          onChange={(e) => setInquiryType(e.target.value as InquiryType)}
          error={fieldErrors.inquiryType}
        >
          {INQUIRY_TYPES.map((opt) => (
            <option key={opt.value} value={opt.value}>
              {opt.label}
            </option>
          ))}
        </Select>
      </div>

      <Input
        id="inquiry-subject"
        label="Subject"
        required
        placeholder="Senior Backend Engineer opportunity or project brief"
        value={subject}
        onChange={(e) => setSubject(e.target.value)}
        error={fieldErrors.subject}
      />

      <Textarea
        id="inquiry-message"
        label="Message"
        required
        rows={5}
        placeholder="Share details about your project, role, timeline, or question..."
        value={message}
        onChange={(e) => setMessage(e.target.value)}
        error={fieldErrors.message}
      />

      <Button type="submit" size="lg" loading={submitting} className="w-full sm:w-auto">
        <Send className="h-4 w-4" aria-hidden="true" />
        {submitting ? "Sending..." : "Send Message"}
      </Button>
    </form>
  );
}
