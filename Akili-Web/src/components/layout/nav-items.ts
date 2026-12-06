import { BarChart3, BookOpen, Building2, Home, LayoutDashboard, Library, Settings2, User, Users, type LucideIcon } from 'lucide-react';

export interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
}

/** Espace élève. */
export const navItems: NavItem[] = [
  { to: '/', label: 'Accueil', icon: Home },
  { to: '/cours', label: 'Cours', icon: BookOpen },
  { to: '/progres', label: 'Progrès', icon: BarChart3 },
  { to: '/profil', label: 'Profil', icon: User },
];

/** Espace de gestion (rôle admin) : pas de cours ni d'XP personnels. */
export const adminNavItems: NavItem[] = [
  { to: '/admin', label: 'Tableau de bord', icon: LayoutDashboard },
  { to: '/admin/eleves', label: 'Élèves', icon: Users },
  { to: '/admin/etablissements', label: 'Établissements', icon: Building2 },
  { to: '/admin/catalogue', label: 'Catalogue', icon: Library },
  { to: '/admin/reglages', label: 'Réglages', icon: Settings2 },
  { to: '/admin/compte', label: 'Compte', icon: User },
];

/** Espace enseignant spécialisé : élèves suivis et leur profil d'adaptation. */
export const teacherNavItems: NavItem[] = [
  { to: '/enseignant', label: 'Mes élèves', icon: Users },
  { to: '/enseignant/compte', label: 'Compte', icon: User },
];
