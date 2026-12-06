import { useNavigate } from 'react-router-dom';
import { Camera, BookOpen, BarChart3, Mic, ChevronRight, Flame, Star } from 'lucide-react';
import { toast } from 'sonner';
import AppShell from '@/components/layout/AppShell';
import { useAuth } from '@/contexts/AuthContext';
import { getFirstName } from '@/lib/display-name';
import { useProfile } from '@/hooks/api/useProfile';
import { useProgress } from '@/hooks/api/useProgress';

interface QuickAction {
  label: string;
  icon: typeof Camera;
  onClick: () => void;
}

const Home = () => {
  const navigate = useNavigate();
  const { user } = useAuth();
  const { data: profile } = useProfile();
  const { data: progress } = useProgress();

  const firstName = getFirstName(profile, user) || 'à toi';

  const soon = (feature: string) => () => toast(`${feature} — bientôt disponible`);

  const actions: QuickAction[] = [
    { label: 'Prendre une photo de ton cours', icon: Camera, onClick: soon('La prise de photo') },
    { label: 'Mes révisions', icon: BookOpen, onClick: () => navigate('/cours') },
    { label: 'Ma progression', icon: BarChart3, onClick: () => navigate('/progres') },
  ];

  return (
    <AppShell title="AKILI">
      <div className="mb-6">
        <h1 className="text-2xl font-semibold text-foreground">Bonjour {firstName} !</h1>
        <p className="mt-1 text-sm text-muted-foreground">Prêt à faire le point sur tes cours ?</p>
      </div>

      {progress && (
        <button
          type="button"
          onClick={() => navigate('/progres')}
          className="mb-6 flex w-full items-center gap-4 rounded-2xl bg-secondary px-4 py-3 text-left"
        >
          <span className="flex items-center gap-1.5 text-sm font-semibold text-foreground">
            <Star className="h-4 w-4 text-brand" />
            Niv. {progress.summary.level?.level ?? 1} · {progress.summary.level?.title}
          </span>
          <span className="text-sm text-muted-foreground">{progress.summary.totalXp} XP</span>
          <span className="ml-auto flex items-center gap-1 text-sm font-semibold text-foreground">
            <Flame className={progress.streak.activeToday ? 'h-4 w-4 text-orange-500' : 'h-4 w-4 text-muted-foreground'} />
            {progress.streak.current} j
          </span>
        </button>
      )}

      <div className="flex flex-col gap-3">
        {actions.map(({ label, icon: Icon, onClick }) => (
          <button
            key={label}
            type="button"
            onClick={onClick}
            className="flex items-center gap-4 rounded-2xl border border-border bg-card px-4 py-4 text-left shadow-sm transition-transform hover:-translate-y-0.5 hover:shadow-md"
          >
            <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-primary text-primary-foreground">
              <Icon className="h-5 w-5" strokeWidth={2} />
            </span>
            <span className="flex-1 text-sm font-medium text-foreground">{label}</span>
            <ChevronRight className="h-4 w-4 text-muted-foreground" />
          </button>
        ))}
      </div>

      <button
        type="button"
        onClick={soon('Le dialogue vocal avec AKILI')}
        className="mt-6 flex w-full items-center gap-3 rounded-2xl bg-secondary px-4 py-3 text-left"
      >
        <Mic className="h-5 w-5 text-brand" strokeWidth={2} />
        <span className="text-sm font-medium text-foreground">
          Tu as un doute ? <span className="text-muted-foreground">Parle à AKILI</span>
        </span>
      </button>
    </AppShell>
  );
};

export default Home;
