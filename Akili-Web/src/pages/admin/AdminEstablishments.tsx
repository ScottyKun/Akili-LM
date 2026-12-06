import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Building2, ChevronRight } from 'lucide-react';
import { AdminShell } from '@/components/layout/AppShell';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { card, input, notify } from '@/components/admin/admin-ui';
import { useEstablishments, useSaveEstablishment } from '@/hooks/api/useEstablishments';

/** Établissements : création et accès au détail (personnels, élèves rattachés). */
const AdminEstablishments = () => {
  const { data, isLoading, error, refetch } = useEstablishments();
  const save = useSaveEstablishment();
  const [name, setName] = useState('');
  const [city, setCity] = useState('');

  const create = () =>
    save.mutate(
      { name: name.trim(), city: city.trim() || null },
      { ...notify, onSuccess: () => { notify.onSuccess(); setName(''); setCity(''); } },
    );

  return (
    <AdminShell>
      <h1 className="mb-4 text-xl font-semibold text-foreground">Établissements</h1>

      <section className={`${card} mb-4 space-y-3`}>
        <h2 className="text-sm font-semibold text-foreground">Nouvel établissement</h2>
        <div className="flex flex-wrap gap-2">
          <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Nom" aria-label="Nom" maxLength={120} className={`${input} flex-1`} />
          <input value={city} onChange={(e) => setCity(e.target.value)} placeholder="Ville" aria-label="Ville" maxLength={80} className={`${input} w-40`} />
          <button
            type="button"
            disabled={!name.trim() || save.isPending}
            onClick={create}
            className="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-50"
          >
            Créer
          </button>
        </div>
      </section>

      {isLoading && <LoadingBlock />}
      {error && <ErrorBlock error={error} onRetry={() => refetch()} />}
      {data && data.length === 0 && <p className="text-sm text-muted-foreground">Aucun établissement pour l’instant.</p>}
      {data && data.length > 0 && (
        <ul className="space-y-2">
          {data.map((e) => (
            <li key={e.id}>
              <Link to={`/admin/etablissements/${e.id}`} className={`${card} flex items-center gap-3 hover:bg-secondary`}>
                <Building2 className="h-5 w-5 shrink-0 text-muted-foreground" />
                <div className="min-w-0 flex-1">
                  <p className="truncate font-semibold text-foreground">
                    {e.name}
                    {!e.active && <span className="ml-2 text-xs font-normal text-muted-foreground">(inactif)</span>}
                  </p>
                  <p className="truncate text-xs text-muted-foreground">
                    {e.city ? `${e.city} · ` : ''}
                    {e.studentCount} élève{e.studentCount > 1 ? 's' : ''} · {e.staffCount} personnel{e.staffCount > 1 ? 's' : ''}
                  </p>
                </div>
                <ChevronRight className="h-4 w-4 text-muted-foreground" />
              </Link>
            </li>
          ))}
        </ul>
      )}
    </AdminShell>
  );
};

export default AdminEstablishments;
