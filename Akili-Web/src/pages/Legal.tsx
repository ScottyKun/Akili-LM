import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import MarkdownRenderer from '@/components/chat/MarkdownRenderer';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { useLegalDocument } from '@/hooks/api/useLegal';

/** Document juridique (public : consultable avant l'inscription). Le texte est versionné côté backend. */
const Legal = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  // Ouvert depuis l'appli : retour à la page précédente (le formulaire garde sa saisie). Lien direct : accueil.
  const back = () => (location.key !== 'default' ? navigate(-1) : navigate('/', { replace: true }));
  const { data: doc, isLoading, error, refetch } = useLegalDocument(id);

  return (
    <div className="min-h-screen bg-background px-5 py-8">
      <div className="mx-auto w-full max-w-2xl">
        <div className="mb-6 flex items-center gap-3">
          <button
            type="button"
            onClick={back}
            aria-label="Retour"
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-card shadow-sm"
          >
            <ArrowLeft className="h-4 w-4" />
          </button>
          <span className="font-serif text-xl tracking-wide text-brand">AKILI</span>
        </div>
        {isLoading && <LoadingBlock />}
        {error && <ErrorBlock error={error} onRetry={() => refetch()} />}
        {doc && (
          <article className="rounded-3xl border border-border bg-card p-6 shadow-sm md:p-8">
            <h1 className="text-2xl font-bold text-foreground">{doc.title}</h1>
            <p className="mt-1 text-sm text-muted-foreground">
              Version {doc.version} — publiée le {new Date(doc.publishedAt).toLocaleDateString('fr-FR')}
            </p>
            <hr className="my-5 border-border" />
            <MarkdownRenderer content={doc.content} className="prose prose-sm max-w-none text-foreground" />
          </article>
        )}
      </div>
    </div>
  );
};

export default Legal;
