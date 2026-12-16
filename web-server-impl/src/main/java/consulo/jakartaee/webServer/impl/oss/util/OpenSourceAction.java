/*
 * Copyright (c) 2004 - 2009 by Fuhrer Engineering AG, CH-2504 Biel/Bienne, Switzerland
 */
package consulo.jakartaee.webServer.impl.oss.util;

import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.dataContext.DataContext;
import consulo.dataContext.DataManager;
import consulo.jakartaee.webServer.impl.oss.JavaeeBundle;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.event.details.KeyCode;
import consulo.ui.event.details.KeyStroke;
import consulo.ui.ex.OpenSourceUtil;
import consulo.ui.ex.action.AnAction;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.CustomShortcutSet;

import javax.swing.*;
import java.awt.*;

public class OpenSourceAction extends AnAction {
    private final Component component;

    public OpenSourceAction(JComponent component) {
        super(JavaeeBundle.message("GenericAction.source"), null, PlatformIconGroup.actionsEditsource());
        this.component = component;
        registerCustomShortcutSet(new CustomShortcutSet(KeyStroke.pressed(KeyCode.F4)), component);
    }

    @Override
    @RequiredUIAccess
    public void actionPerformed(AnActionEvent event) {
        DataContext dataContext = DataManager.getInstance().getDataContext(component);
        Project project = dataContext.getData(Project.KEY);
        if (project != null) {
            OpenSourceUtil.openSourcesFrom(project, dataContext, true);
        }
    }
}
