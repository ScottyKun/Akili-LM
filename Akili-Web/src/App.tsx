import { Toaster } from "@/components/ui/toaster";
import { Toaster as Sonner } from "@/components/ui/sonner";
import { TooltipProvider } from "@/components/ui/tooltip";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import { AuthProvider } from "@/contexts/AuthContext";
import { ReadingPreferencesProvider } from "@/contexts/ReadingPreferencesContext";
import ProtectedRoute from "@/components/auth/ProtectedRoute";
import Home from "./pages/Home";
import Cours from "./pages/Cours";
import Progres from "./pages/Progres";
import Profil from "./pages/Profil";
import Session from "./pages/Session";
import CoursMatiere from "./pages/CoursMatiere";
import Legal from "./pages/Legal";
import Notebook from "./pages/Notebook";
import Quiz from "./pages/Quiz";
import FicheRevision from "./pages/FicheRevision";
import Auth from "./pages/Auth";
import NotFound from "./pages/NotFound";
import AdminDashboard from "./pages/admin/AdminDashboard";
import AdminStudents from "./pages/admin/AdminStudents";
import AdminStudent from "./pages/admin/AdminStudent";
import AdminCatalogue from "./pages/admin/AdminCatalogue";
import AdminReglages from "./pages/admin/AdminReglages";
import AdminCompte from "./pages/admin/AdminCompte";
import AdminEstablishments from "./pages/admin/AdminEstablishments";
import AdminEstablishment from "./pages/admin/AdminEstablishment";
import AdminBlocksPreview from "./pages/admin/AdminBlocksPreview";
import TeacherStudents from "./pages/enseignant/TeacherStudents";
import TeacherStudent from "./pages/enseignant/TeacherStudent";
import TeacherCompte from "./pages/enseignant/TeacherCompte";

const queryClient = new QueryClient();

/** Espace élève : un compte admin est redirigé vers /admin, un enseignant spécialisé vers /enseignant. */
const student = (page: React.ReactNode) => <ProtectedRoute fallback={<Auth />}>{page}</ProtectedRoute>;

/** Espace de gestion : un compte élève est redirigé vers l'accueil. */
const admin = (page: React.ReactNode) => (
  <ProtectedRoute fallback={<Auth />} role="admin">
    {page}
  </ProtectedRoute>
);

/** Espace enseignant spécialisé (rôle stocké en base, renvoyé avec le profil). */
const teacher = (page: React.ReactNode) => (
  <ProtectedRoute fallback={<Auth />} role="teacher">
    {page}
  </ProtectedRoute>
);

const AppContent = () => (
  <Routes>
    <Route path="/" element={student(<Home />)} />
    <Route path="/cours" element={student(<Cours />)} />
    <Route path="/cours/:subjectCode" element={student(<CoursMatiere />)} />
    <Route path="/progres" element={student(<Progres />)} />
    <Route path="/profil" element={student(<Profil />)} />
    <Route path="/session" element={<Navigate to="/cours" replace />} />
    <Route path="/session/:sessionId" element={student(<Session />)} />
    <Route path="/notebook" element={student(<Notebook />)} />
    <Route path="/notebook/:id" element={student(<Notebook />)} />
    <Route path="/notebook/:notebookId/quiz/:quizId" element={student(<Quiz />)} />
    <Route path="/notebook/:notebookId/fiche" element={student(<FicheRevision />)} />

    <Route path="/admin" element={admin(<AdminDashboard />)} />
    <Route path="/admin/eleves" element={admin(<AdminStudents />)} />
    <Route path="/admin/eleves/:userId" element={admin(<AdminStudent />)} />
    <Route path="/admin/catalogue" element={admin(<AdminCatalogue />)} />
    <Route path="/admin/reglages" element={admin(<AdminReglages />)} />
    <Route path="/admin/compte" element={admin(<AdminCompte />)} />
    <Route path="/admin/etablissements" element={admin(<AdminEstablishments />)} />
    <Route path="/admin/etablissements/:id" element={admin(<AdminEstablishment />)} />
    <Route path="/admin/apercu-fiche" element={admin(<AdminBlocksPreview />)} />

    <Route path="/enseignant" element={teacher(<TeacherStudents />)} />
    <Route path="/enseignant/eleves/:userId" element={teacher(<TeacherStudent />)} />
    <Route path="/enseignant/compte" element={teacher(<TeacherCompte />)} />

    <Route path="/auth" element={<Auth />} />
    <Route path="/legal/:id" element={<Legal />} />
    <Route path="*" element={<NotFound />} />
  </Routes>
);

const App = () => (
  <QueryClientProvider client={queryClient}>
    <TooltipProvider>
      <AuthProvider>
        <ReadingPreferencesProvider>
          <Toaster />
          <Sonner />
          <BrowserRouter>
            <AppContent />
          </BrowserRouter>
        </ReadingPreferencesProvider>
      </AuthProvider>
    </TooltipProvider>
  </QueryClientProvider>
);

export default App;
