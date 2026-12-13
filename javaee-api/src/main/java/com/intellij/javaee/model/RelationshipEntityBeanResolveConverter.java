/*
 * Copyright 2000-2007 JetBrains s.r.o.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.javaee.model;

import com.intellij.javaee.model.common.ejb.EnterpriseBean;
import com.intellij.javaee.model.common.ejb.EntityBean;
import com.intellij.javaee.model.enums.CmpVersion;
import com.intellij.javaee.model.enums.PersistenceType;
import consulo.util.collection.ContainerUtil;
import consulo.xml.dom.ConvertContext;
import jakarta.annotation.Nonnull;

import java.util.Collection;

/**
 * @author peter
 */
public class RelationshipEntityBeanResolveConverter extends EjbResolveConverter {
    public RelationshipEntityBeanResolveConverter() {
        super(true, false, false);
    }

    @Nonnull
    @Override
    public Collection<? extends EnterpriseBean> getVariants(ConvertContext context) {
        return ContainerUtil.findAll(super.getVariants(context), RelationshipEntityBeanResolveConverter::canAddRelationship);
    }

    public static boolean canAddRelationship(EnterpriseBean ejb) {
        return ejb instanceof EntityBean entityBean
            && entityBean.getPersistenceType().getValue() == PersistenceType.CONTAINER
            && entityBean.getCmpVersion().getValue() == CmpVersion.CmpVersion_2_X
            && entityBean.getLocal().getValue() != null;
    }
}
