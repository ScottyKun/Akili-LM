import { Link, useLocation } from "react-router-dom";
import { useEffect } from "react";

const NotFound = () => {
  const location = useLocation();

  useEffect(() => {
    console.error(
      "404 Error: User attempted to access non-existent route:",
      location.pathname
    );
  }, [location.pathname]);

  return (
    <div className="flex min-h-screen items-center justify-center bg-background px-6">
      <div className="text-center">
        <p className="font-serif text-2xl tracking-wide text-brand">AKILI</p>
        <h1 className="mb-2 mt-4 text-4xl font-bold text-foreground">404</h1>
        <p className="mb-6 text-muted-foreground">Cette page n’existe pas.</p>
        <Link to="/" className="rounded-full bg-primary px-5 py-2.5 text-sm font-semibold text-primary-foreground">
          Retour à l’accueil
        </Link>
      </div>
    </div>
  );
};

export default NotFound;
