import { NavLink } from 'react-router-dom';
import { cn } from '@/lib/utils';
import { adminNavItems, navItems, teacherNavItems, type NavItem } from './nav-items';
import ProfileGate from '@/components/profile/ProfileGate';

interface ShellProps {
  children: React.ReactNode;
  /** Titre affiché dans la barre du haut (mobile). */
  title?: string;
}

interface ShellLayoutProps extends ShellProps {
  items: NavItem[];
  /** Lien « racine » de la navigation (actif seulement sur la page exacte). */
  root: string;
  /** Mention sous le wordmark (ex. « Administration »). */
  caption?: string;
  /** Contenu monté avant la page (ex. étapes bloquantes de l'élève). */
  before?: React.ReactNode;
}

/**
 * Coquille d'appli partagée par tous les écrans connectés.
 * Mobile (< md) : wordmark en haut + barre de navigation fixe en bas (5 items max, DA maquettes).
 * Desktop (>= md) : sidebar fixe à gauche, pas de bottom nav.
 */
const ShellLayout = ({ children, title = 'AKILI', items, root, caption, before }: ShellLayoutProps) => (
  <div className="min-h-screen bg-background">
    {before}
    <aside className="hidden md:fixed md:inset-y-0 md:left-0 md:flex md:w-60 md:flex-col md:border-r md:border-border md:bg-card md:px-4 md:py-6">
      <span className="px-2 font-serif text-2xl tracking-wide text-brand">AKILI</span>
      {caption && <span className="px-2 text-xs font-medium uppercase tracking-wide text-muted-foreground">{caption}</span>}
      <nav className="mt-8 flex flex-col gap-1">
        {items.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            end={to === root}
            className={({ isActive }) =>
              cn(
                'flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors',
                isActive ? 'bg-primary text-primary-foreground' : 'text-foreground/70 hover:bg-secondary',
              )
            }
          >
            <Icon className="h-5 w-5" strokeWidth={2} />
            {label}
          </NavLink>
        ))}
      </nav>
    </aside>

    <header className="flex flex-col items-center border-b border-border bg-card px-4 py-3 md:hidden">
      <span className="font-serif text-xl tracking-wide text-brand">{title}</span>
      {caption && <span className="text-[10px] font-medium uppercase tracking-wide text-muted-foreground">{caption}</span>}
    </header>

    <main className="pb-24 md:pb-8 md:pl-60">
      <div className="mx-auto w-full max-w-2xl px-4 py-6">{children}</div>
    </main>

    <nav className="fixed inset-x-0 bottom-0 z-10 flex items-stretch justify-around border-t border-border bg-card px-2 pb-[env(safe-area-inset-bottom)] md:hidden">
      {items.map(({ to, label, icon: Icon }) => (
        <NavLink
          key={to}
          to={to}
          end={to === root}
          className={({ isActive }) =>
            cn(
              'flex flex-1 flex-col items-center gap-1 py-2 text-[11px] font-medium transition-colors',
              isActive ? 'text-primary' : 'text-foreground/50',
            )
          }
        >
          <Icon className="h-5 w-5" strokeWidth={2} />
          <span className="truncate">{label}</span>
        </NavLink>
      ))}
    </nav>
  </div>
);

/** Espace élève : navigation élève + étapes bloquantes (profil incomplet, accords à renouveler). */
const AppShell = (props: ShellProps) => <ShellLayout {...props} items={navItems} root="/" before={<ProfileGate />} />;

/** Espace de gestion : navigation admin, sans profil élève ni XP. */
export const AdminShell = (props: ShellProps) => <ShellLayout {...props} items={adminNavItems} root="/admin" caption="Administration" />;

/** Espace enseignant spécialisé : pas de profil élève ni d'XP. */
export const TeacherShell = (props: ShellProps) => (
  <ShellLayout {...props} items={teacherNavItems} root="/enseignant" caption="Enseignant spécialisé" />
);

export default AppShell;
