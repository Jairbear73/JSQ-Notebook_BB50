package com.jsq.notebook.ui;

import com.jsq.notebook.model.CustomField;
import com.jsq.notebook.model.Notebook;
import com.jsq.notebook.model.Page;
import com.jsq.notebook.model.Section;
import com.jsq.notebook.storage.NotebookStoreManager;
import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.FieldChangeListener;
import net.rim.device.api.ui.Font;
import net.rim.device.api.ui.MenuItem;
import net.rim.device.api.ui.UiApplication;
import net.rim.device.api.ui.component.ButtonField;
import net.rim.device.api.ui.component.Dialog;
import net.rim.device.api.ui.component.LabelField;
import net.rim.device.api.ui.component.Menu;
import net.rim.device.api.ui.component.ObjectChoiceField;
import net.rim.device.api.ui.component.SeparatorField;
import net.rim.device.api.ui.container.HorizontalFieldManager;
import net.rim.device.api.ui.container.PopupScreen;
import net.rim.device.api.ui.container.VerticalFieldManager;

import java.util.Vector;

/**
 * Popup dialog for moving or copying a Page to another Section or Notebook.
 */
public class MoveCopyPagePopup extends PopupScreen {

    public interface Listener {
        void onPageMovedOrCopied(boolean moved, Notebook destNotebook, Section destSection);
    }

    private Notebook sourceNotebook;
    private Section sourceSection;
    private Page page;
    private Listener listener;

    private Vector notebooks;
    private Vector currentSections;
    private ObjectChoiceField notebookChoice;
    private ObjectChoiceField sectionChoice;

    private MoveCopyPagePopup(Notebook sourceNotebook, Section sourceSection, Page page, Listener listener) {
        super(new VerticalFieldManager());
        this.sourceNotebook = sourceNotebook;
        this.sourceSection = sourceSection;
        this.page = page;
        this.listener = listener;

        LabelField header = new LabelField("Move / Copy Page");
        header.setFont(Font.getDefault().derive(Font.BOLD));
        add(header);
        add(new LabelField("Page: " + page.getTitle()));
        add(new SeparatorField());

        notebooks = NotebookStoreManager.getInstance().getNotebooks();
        int nbCount = notebooks != null ? notebooks.size() : 0;
        String[] nbNames = new String[nbCount];
        int initialNbIdx = 0;
        for (int i = 0; i < nbCount; i++) {
            Notebook nb = (Notebook) notebooks.elementAt(i);
            nbNames[i] = nb.getName();
            if (nb == sourceNotebook) {
                initialNbIdx = i;
            }
        }

        notebookChoice = new ObjectChoiceField("Notebook: ", nbNames, initialNbIdx);
        add(notebookChoice);

        sectionChoice = new ObjectChoiceField("Section: ", new String[] { "" }, 0);
        updateSectionsForSelectedNotebook(true);
        add(sectionChoice);

        notebookChoice.setChangeListener(new FieldChangeListener() {
            public void fieldChanged(Field field, int context) {
                updateSectionsForSelectedNotebook(false);
            }
        });

        add(new SeparatorField());

        HorizontalFieldManager buttonBar = new HorizontalFieldManager(Field.FIELD_HCENTER);
        ButtonField moveBtn = new ButtonField("Move", ButtonField.CONSUME_CLICK);
        ButtonField copyBtn = new ButtonField("Copy", ButtonField.CONSUME_CLICK);
        ButtonField cancelBtn = new ButtonField("Cancel", ButtonField.CONSUME_CLICK);

        moveBtn.setChangeListener(new FieldChangeListener() {
            public void fieldChanged(Field field, int context) {
                executeMoveOrCopy(true);
            }
        });
        copyBtn.setChangeListener(new FieldChangeListener() {
            public void fieldChanged(Field field, int context) {
                executeMoveOrCopy(false);
            }
        });
        cancelBtn.setChangeListener(new FieldChangeListener() {
            public void fieldChanged(Field field, int context) {
                close();
            }
        });

        buttonBar.add(moveBtn);
        buttonBar.add(copyBtn);
        buttonBar.add(cancelBtn);
        add(buttonBar);
    }

    public static void show(Notebook sourceNotebook, Section sourceSection, Page page, Listener listener) {
        if (page == null || sourceSection == null) {
            return;
        }
        Vector allNotebooks = NotebookStoreManager.getInstance().getNotebooks();
        if (allNotebooks == null || allNotebooks.size() == 0) {
            Dialog.alert("No notebooks available.");
            return;
        }
        UiApplication.getUiApplication().pushScreen(
                new MoveCopyPagePopup(sourceNotebook, sourceSection, page, listener));
    }

    private Notebook getSelectedNotebook() {
        if (notebooks == null || notebooks.size() == 0) {
            return null;
        }
        int idx = notebookChoice.getSelectedIndex();
        if (idx >= 0 && idx < notebooks.size()) {
            return (Notebook) notebooks.elementAt(idx);
        }
        return null;
    }

    private Section getSelectedSection() {
        if (currentSections == null || currentSections.size() == 0) {
            return null;
        }
        int idx = sectionChoice.getSelectedIndex();
        if (idx >= 0 && idx < currentSections.size()) {
            return (Section) currentSections.elementAt(idx);
        }
        return null;
    }

    private void updateSectionsForSelectedNotebook(boolean selectSourceSection) {
        Notebook nb = getSelectedNotebook();
        currentSections = nb != null ? nb.getSections() : new Vector();
        int secCount = currentSections != null ? currentSections.size() : 0;
        if (secCount == 0) {
            sectionChoice.setChoices(new String[] { "<No Sections>" });
            sectionChoice.setSelectedIndex(0);
            return;
        }
        String[] secNames = new String[secCount];
        int initialSecIdx = 0;
        for (int i = 0; i < secCount; i++) {
            Section sec = (Section) currentSections.elementAt(i);
            secNames[i] = sec.getName();
            if (selectSourceSection && sec == sourceSection) {
                initialSecIdx = i;
            }
        }
        sectionChoice.setChoices(secNames);
        sectionChoice.setSelectedIndex(initialSecIdx);
    }

    private void executeMoveOrCopy(boolean move) {
        Notebook destNotebook = getSelectedNotebook();
        Section destSection = getSelectedSection();
        if (destNotebook == null || destSection == null) {
            Dialog.alert("Please select a notebook with at least one section.");
            return;
        }
        if (move && destSection == sourceSection) {
            Dialog.alert("Page is already in this section.");
            return;
        }

        long now = System.currentTimeMillis();
        if (move) {
            sourceSection.removePage(page.getId());
            page.setSectionId(destSection.getId());
            destSection.applyTemplateToPage(page);
            destSection.addPage(page);
            if (sourceNotebook != null) {
                sourceNotebook.setModifiedTime(now);
            }
            destNotebook.setModifiedTime(now);
        } else {
            long newId = NotebookStoreManager.getInstance().nextId();
            String copyTitle = (destSection == sourceSection)
                    ? (page.getTitle() + " (Copy)")
                    : page.getTitle();
            Page copy = new Page(newId, destSection.getId(), copyTitle);
            copy.setNotes(page.getNotes());
            Vector origFields = page.getCustomFields();
            if (origFields != null) {
                for (int i = 0; i < origFields.size(); i++) {
                    CustomField cf = (CustomField) origFields.elementAt(i);
                    copy.addCustomField(new CustomField(
                            cf.getKey(),
                            cf.getLabel(),
                            cf.getFieldType(),
                            cf.getValue(),
                            cf.isPageSpecific()));
                }
            }
            destSection.applyTemplateToPage(copy);
            destSection.addPage(copy);
            destNotebook.setModifiedTime(now);
        }

        NotebookStoreManager.getInstance().commit();
        close();
        if (listener != null) {
            listener.onPageMovedOrCopied(move, destNotebook, destSection);
        }
    }

    protected void makeMenu(Menu menu, int instance) {
        menu.add(new MenuItem("Move", 100, 10) {
            public void run() {
                executeMoveOrCopy(true);
            }
        });
        menu.add(new MenuItem("Copy", 110, 15) {
            public void run() {
                executeMoveOrCopy(false);
            }
        });
        menu.add(new MenuItem("Cancel", 200, 20) {
            public void run() {
                close();
            }
        });
    }
}
