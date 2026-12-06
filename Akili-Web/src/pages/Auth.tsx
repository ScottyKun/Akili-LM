import AuthForm from '@/components/auth/AuthForm';
import DemoBanner from '@/components/layout/DemoBanner';

const Auth = () => {
  return (
    <div className="min-h-screen bg-gradient-to-b from-background to-secondary">
      <DemoBanner />
      <div className="mx-auto w-full max-w-md px-5 py-8">
        <AuthForm />
      </div>
    </div>
  );
};

export default Auth;
