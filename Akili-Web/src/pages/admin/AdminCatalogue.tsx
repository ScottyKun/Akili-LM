import { useState } from 'react';
import { AdminShell } from '@/components/layout/AppShell';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { GradeEditor, NewGrade, SubjectRow } from '@/components/admin/CatalogEditors';
import { card, emptySubject } from '@/components/admin/admin-ui';
import { useAdminCatalog, useReorderCatalog } from '@/hooks/api/useAdmin';
import { errorMessage } from '@/lib/error-message';
import { toast } from 'sonner';

/** Codes dans le nouvel ordre après avoir échangé la ligne {@code index} avec sa voisine. */
const swapped = (codes: string[], index: number, offset: -1 | 1) => {
  const next = [...codes];
  [next[index], next[index + offset]] = [next[index + offset], next[index]];
  return next;
};

/** Catalogue : matières, classes et programme de chaque classe (matières proposées et cochées par défaut). */
const AdminCatalogue = () => {
  const { data: catalog, isLoading, error, refetch } = useAdminCatalog();
  const [newSubjectKey, setNewSubjectKey] = useState(0);
  const reorderSubjects = useReorderCatalog('subjects');
  const reorderGrades = useReorderCatalog('grades');
  const onError = { onError: (e: unknown) => toast.error(errorMessage(e)) };

  const moves = (codes: string[], reorder: typeof reorderSubjects) => (index: number) => ({
    up: index > 0 ? () => reorder.mutate(swapped(codes, index, -1), onError) : undefined,
    down: index < codes.length - 1 ? () => reorder.mutate(swapped(codes, index, 1), onError) : undefined,
    busy: reorder.isPending,
  });

  return (
    <AdminShell>
      <h1 className="mb-4 text-xl font-semibold text-foreground">Catalogue</h1>
      {isLoading ? (
        <LoadingBlock />
      ) : error || !catalog ? (
        <ErrorBlock error={error} onRetry={() => refetch()} />
      ) : (
        <Tabs defaultValue="subjects">
          <TabsList className="mb-4 grid w-full grid-cols-2 rounded-full">
            <TabsTrigger value="subjects" className="rounded-full">Matières</TabsTrigger>
            <TabsTrigger value="grades" className="rounded-full">Classes et programmes</TabsTrigger>
          </TabsList>
          <TabsContent value="subjects">
            <div className={card}>
              <SubjectRow key={`new-${newSubjectKey}`} initial={emptySubject} isNew onSaved={() => setNewSubjectKey((k) => k + 1)} />
              {catalog.subjects.map((s, i, all) => (
                <SubjectRow key={s.code} initial={s} move={moves(all.map((x) => x.code), reorderSubjects)(i)} />
              ))}
            </div>
          </TabsContent>
          <TabsContent value="grades">
            <p className="mb-3 px-1 text-xs text-muted-foreground">
              Le nom de la classe (ex. « 6e », « Terminale ») est celui que voient les élèves. Le renommer met à jour son
              programme et ses élèves. Les flèches règlent l’ordre d’affichage.
            </p>
            <div className="space-y-4">
              <NewGrade />
              {catalog.grades.map((g, i, all) => (
                <GradeEditor key={g.code} grade={g} subjects={catalog.subjects} move={moves(all.map((x) => x.code), reorderGrades)(i)} />
              ))}
            </div>
          </TabsContent>
        </Tabs>
      )}
    </AdminShell>
  );
};

export default AdminCatalogue;
