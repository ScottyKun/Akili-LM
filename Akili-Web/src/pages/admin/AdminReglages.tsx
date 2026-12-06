import { Link } from 'react-router-dom';
import { Eye } from 'lucide-react';
import { AdminShell } from '@/components/layout/AppShell';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { LegalEditor, LevelsEditor, RulesEditor } from '@/components/admin/SettingsEditors';

/** Réglages : barème des XP, grille des niveaux, documents juridiques versionnés. */
const AdminReglages = () => (
  <AdminShell>
    <h1 className="mb-4 text-xl font-semibold text-foreground">Réglages</h1>
    <Link
      to="/admin/apercu-fiche"
      className="mb-4 flex items-center gap-2 rounded-3xl border border-border bg-card p-4 text-sm font-medium text-foreground hover:bg-secondary"
    >
      <Eye className="h-4 w-4" /> Aperçu d’une fiche et des réglages de lecture
    </Link>
    <Tabs defaultValue="rules">
      <TabsList className="mb-4 grid w-full grid-cols-3 rounded-full">
        <TabsTrigger value="rules" className="rounded-full">Barème XP</TabsTrigger>
        <TabsTrigger value="levels" className="rounded-full">Niveaux</TabsTrigger>
        <TabsTrigger value="legal" className="rounded-full">Documents</TabsTrigger>
      </TabsList>
      <TabsContent value="rules"><RulesEditor /></TabsContent>
      <TabsContent value="levels"><LevelsEditor /></TabsContent>
      <TabsContent value="legal"><LegalEditor /></TabsContent>
    </Tabs>
  </AdminShell>
);

export default AdminReglages;
