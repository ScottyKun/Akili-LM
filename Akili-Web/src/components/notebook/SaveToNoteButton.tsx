
import React from 'react';
import { Button } from '@/components/ui/button';
import { FileText } from 'lucide-react';
import { useNotes } from '@/hooks/useNotes';

interface SaveToNoteButtonProps {
  content: string | { segments: any[]; citations: any[] };
  notebookId?: string;
  onSaved?: () => void;
}

const SaveToNoteButton = ({ content, notebookId, onSaved }: SaveToNoteButtonProps) => {
  const { createNote, isCreating } = useNotes(notebookId);

  const handleSaveToNote = () => {
    if (!notebookId) return;
    
    console.log('SaveToNoteButton: Saving content:', content);
    console.log('SaveToNoteButton: Content type:', typeof content);
    console.log('SaveToNoteButton: Is object with segments:', typeof content === 'object' && content && 'segments' in content);
    
    let contentText: string;
    let title: string;
    let source_type: 'user' | 'ai_response';
    let extracted_text: string | undefined;
    
    const isAIResponse = typeof content === 'object' && content && 'segments' in content && Array.isArray(content.segments);
    
    if (isAIResponse) {
      console.log('SaveToNoteButton: Detected AI response with segments');
      contentText = JSON.stringify(content);
      const firstSegmentText = content.segments[0]?.text || 'Réponse d’AKILI';
      title = firstSegmentText.length > 50 ? firstSegmentText.substring(0, 47) + '...' : firstSegmentText;
      source_type = 'ai_response';
      
      extracted_text = content.segments
        .slice(0, 3)
        .map((segment: any) => segment.text)
        .join(' ')
        .substring(0, 200);
    } else {
      console.log('SaveToNoteButton: Detected user message');
      const contentString = typeof content === 'string' ? content : String(content);
      contentText = contentString;
      const firstLine = contentString.split('\n')[0];
      title = firstLine.length > 50 ? firstLine.substring(0, 47) + '...' : firstLine;
      source_type = 'user';
      extracted_text = undefined; // User notes don't need extracted text
    }
    
    console.log('SaveToNoteButton: Final source_type:', source_type);
    console.log('SaveToNoteButton: Final title:', title);
    
    createNote({ title, content: contentText, source_type, extracted_text });
    onSaved?.();
  };

  if (!notebookId) return null;

  return (
    <Button
      variant="ghost"
      size="sm"
      onClick={handleSaveToNote}
      disabled={isCreating}
      className="flex items-center space-x-1 text-muted-foreground hover:text-foreground"
    >
      <FileText className="h-3 w-3" />
      <span className="text-xs">{isCreating ? 'Enregistrement…' : 'Enregistrer en note'}</span>
    </Button>
  );
};

export default SaveToNoteButton;
