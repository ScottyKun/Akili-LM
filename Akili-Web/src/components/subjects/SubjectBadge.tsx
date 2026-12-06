import { cn } from '@/lib/utils';
import { subjectIcon } from '@/lib/subject-icons';
import type { Subject } from '@/lib/api/types';

const sizes = {
  sm: { box: 'h-8 w-8', icon: 'h-4 w-4' },
  md: { box: 'h-10 w-10', icon: 'h-5 w-5' },
  lg: { box: 'h-14 w-14', icon: 'h-7 w-7' },
};

interface SubjectBadgeProps {
  subject: Pick<Subject, 'icon' | 'color' | 'label'>;
  size?: keyof typeof sizes;
  className?: string;
}

/** Pastille ronde colorée avec l'icône de la matière (couleur et icône viennent du catalogue). */
const SubjectBadge = ({ subject, size = 'md', className }: SubjectBadgeProps) => {
  const Icon = subjectIcon(subject.icon);
  return (
    <span
      className={cn('flex shrink-0 items-center justify-center rounded-full text-white', sizes[size].box, className)}
      style={{ backgroundColor: subject.color }}
      aria-hidden
    >
      <Icon className={sizes[size].icon} strokeWidth={2} />
    </span>
  );
};

export default SubjectBadge;
