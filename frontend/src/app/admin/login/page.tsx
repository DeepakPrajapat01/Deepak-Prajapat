"use client";

import { ArrowLeft, Eye, EyeOff, Lock, ShieldCheck } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/FormFields";
import { ThemeToggle } from "@/components/ui/ThemeToggle";
import { useToast } from "@/components/ui/ToastProvider";
import { fetchCsrf, getAuthMe, loginAdmin } from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";

export default function AdminLoginPage() {
  const router = useRouter();
  const { toast } = useToast();

  const [checkingSession, setCheckingSession] = useState(true);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    let active = true;
    async function init() {
      try {
        await fetchCsrf().catch(() => undefined);
        const me = await getAuthMe();
        if (active && me?.id) {
          router.replace("/admin");
          return;
        }
      } catch {
        // Not authenticated; remain on login page
      } finally {
        if (active) setCheckingSession(false);
      }
    }
    void init();

    const handlePageShow = (event: PageTransitionEvent) => {
      if (event.persisted) {
        setEmail("");
        setPassword("");
        setShowPassword(false);
        setErrorMessage(null);
        setFieldErrors({});
        void init();
      }
    };

    window.addEventListener("pageshow", handlePageShow);
    return () => {
      active = false;
      window.removeEventListener("pageshow", handlePageShow);
    };
  }, [router]);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setErrorMessage(null);
    setFieldErrors({});

    const nextErrors: Record<string, string> = {};
    if (!email.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      nextErrors.email = "Please enter a valid admin email address.";
    }
    if (!password) {
      nextErrors.password = "Password is required.";
    }
    if (Object.keys(nextErrors).length > 0) {
      setFieldErrors(nextErrors);
      return;
    }

    setSubmitting(true);
    try {
      await loginAdmin({ email: email.trim(), password });
      setEmail("");
      setPassword("");
      setShowPassword(false);
      toast({
        title: "Welcome back",
        description: "Signed in to portfolio admin dashboard.",
        variant: "success",
      });
      router.replace("/admin");
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.fieldErrors) setFieldErrors(err.fieldErrors);
        if (err.status === 429) {
          setErrorMessage(
            "Too many login attempts. Please wait before trying again.",
          );
        } else if (err.status === 401 || err.status === 403) {
          setErrorMessage("Invalid email or password.");
        } else {
          setErrorMessage(err.detail || "Unable to sign in.");
        }
      } else {
        setErrorMessage("Network error while connecting to authentication service.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="relative flex min-h-screen flex-col items-center justify-center bg-[var(--bg-primary)] px-4 py-12">
      <div className="absolute top-4 right-4 left-4 flex items-center justify-between sm:top-6 sm:right-8 sm:left-8">
        <Link
          href="/"
          className="inline-flex items-center gap-2 rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] px-3.5 py-2 text-xs font-medium text-[var(--text-secondary)] transition-colors hover:text-[var(--text-primary)]"
        >
          <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
          Back to Portfolio
        </Link>
        <ThemeToggle />
      </div>

      <div className="w-full max-w-md rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-8 shadow-sm">
        <div className="mb-6 flex flex-col items-center text-center">
          <div className="mb-4 flex h-11 w-11 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-muted)] font-mono text-sm font-semibold text-[var(--accent-primary)]">
            ~/
          </div>
          <h1 className="text-xl font-bold tracking-tight text-[var(--text-primary)]">
            Admin Sign In
          </h1>
          <p className="mt-1.5 text-sm text-[var(--text-secondary)]">
            Session-authenticated portfolio management console
          </p>
        </div>

        {checkingSession ? (
          <div className="py-10 text-center text-sm text-[var(--text-secondary)]">
            Verifying session...
          </div>
        ) : (
          <form onSubmit={handleSubmit} noValidate className="space-y-5">
            {errorMessage ? (
              <div
                role="alert"
                className="rounded-xl border border-rose-500/30 bg-rose-500/10 px-4 py-3 text-sm text-rose-700 dark:text-rose-300"
              >
                {errorMessage}
              </div>
            ) : null}

            <Input
              id="admin-email"
              name="email"
              label="Email Address"
              type="email"
              autoComplete="email"
              required
              placeholder="admin@example.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              error={fieldErrors.email}
            />

            <div className="w-full">
              <label
                htmlFor="admin-password"
                className="mb-1.5 block text-xs font-semibold tracking-wide text-[var(--text-primary)] uppercase"
              >
                Password <span className="text-rose-500">*</span>
              </label>
              <div className="relative">
                <input
                  id="admin-password"
                  name="password"
                  type={showPassword ? "text" : "password"}
                  autoComplete="current-password"
                  required
                  placeholder="Enter your password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  aria-invalid={fieldErrors.password ? "true" : undefined}
                  className={`w-full rounded-xl border bg-[var(--bg-card)] py-2.5 pr-11 pl-3.5 text-sm text-[var(--text-primary)] placeholder:text-[var(--text-secondary)]/60 focus:outline-none focus:ring-2 ${
                    fieldErrors.password
                      ? "border-rose-500 focus:border-rose-500 focus:ring-rose-500/20"
                      : "border-[var(--border-color)] focus:border-[var(--accent-primary)] focus:ring-[var(--accent-primary)]/20"
                  }`}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((prev) => !prev)}
                  aria-label={showPassword ? "Hide password" : "Show password"}
                  className="absolute top-1/2 right-2.5 -translate-y-1/2 rounded-lg p-1.5 text-[var(--text-secondary)] hover:bg-[var(--bg-muted)] hover:text-[var(--text-primary)]"
                >
                  {showPassword ? (
                    <EyeOff className="h-4 w-4" aria-hidden="true" />
                  ) : (
                    <Eye className="h-4 w-4" aria-hidden="true" />
                  )}
                </button>
              </div>
              {fieldErrors.password ? (
                <p className="mt-1.5 text-xs text-rose-600 dark:text-rose-400">
                  {fieldErrors.password}
                </p>
              ) : null}
            </div>

            <Button type="submit" size="lg" loading={submitting} className="w-full">
              <Lock className="h-4 w-4" aria-hidden="true" />
              {submitting ? "Signing in..." : "Sign In"}
            </Button>

            <div className="flex items-center justify-center gap-2 pt-2 text-xs text-[var(--text-secondary)]">
              <ShieldCheck className="h-3.5 w-3.5 text-[var(--accent-secondary)]" aria-hidden="true" />
              <span>Protected by HTTP-only session &amp; CSRF verification</span>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
