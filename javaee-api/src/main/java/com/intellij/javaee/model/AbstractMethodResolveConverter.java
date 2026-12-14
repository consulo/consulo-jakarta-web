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

import com.intellij.java.language.psi.PsiClass;
import com.intellij.java.language.psi.PsiMethod;
import com.intellij.java.language.psi.PsiParameter;
import com.intellij.java.language.psi.PsiType;
import com.intellij.javaee.model.xml.JavaeeDomModelElement;
import com.intellij.javaee.model.xml.ejb.MethodParams;
import consulo.application.util.function.CommonProcessors;
import consulo.language.editor.localize.CodeInsightLocalize;
import consulo.language.psi.PsiElement;
import consulo.util.collection.ContainerUtil;
import consulo.util.lang.Comparing;
import consulo.util.lang.ref.SimpleReference;
import consulo.xml.dom.ConvertContext;
import consulo.xml.dom.GenericDomValue;
import consulo.xml.dom.ResolvingConverter;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * @author peter
 * @deprecated use consulo.xml.util.xml.converters.AbstractMethodResolveConverter
 */
@Deprecated
public abstract class AbstractMethodResolveConverter<T extends JavaeeDomModelElement> extends ResolvingConverter<PsiMethod> {
    public static final String ALL_METHODS = "*";
    private final Class<T> myDomMethodClass;

    protected AbstractMethodResolveConverter(Class<T> domMethodClass) {
        myDomMethodClass = domMethodClass;
    }

    @Nonnull
    protected abstract Collection<PsiClass> getPsiClasses(T parent, ConvertContext context);

    @Nullable
    protected abstract MethodParams getMethodParams(@Nonnull T parent);

    @Override
    public void bindReference(GenericDomValue<PsiMethod> genericValue, ConvertContext context, PsiElement element) {
        assert element instanceof PsiMethod : "PsiMethod expected";
        PsiMethod psiMethod = (PsiMethod) element;
        T parent = getParent(context);
        MethodParams methodParams = getMethodParams(parent);
        genericValue.setStringValue(psiMethod.getName());
        if (methodParams != null) {
            methodParams.undefine();
            for (PsiParameter parameter : psiMethod.getParameterList().getParameters()) {
                methodParams.addMethodParam().setValue(parameter.getType());
            }
        }
    }

    public String getErrorMessage(String s, ConvertContext context) {
        T t = getParent(context);
        return CodeInsightLocalize.errorCannotResolve01("method", getReferenceCanonicalText(s, getMethodParams(t))).get();
    }

    @Nonnull
    protected final T getParent(ConvertContext context) {
        return context.getInvocationElement().getParentOfType(myDomMethodClass, true);
    }

    @Override
    public boolean isReferenceTo(@Nonnull PsiElement element, String stringValue, PsiMethod resolveResult, ConvertContext context) {
        if (super.isReferenceTo(element, stringValue, resolveResult, context)) {
            return true;
        }

        SimpleReference<Boolean> result = new SimpleReference<>(Boolean.FALSE);
        processMethods(context, method -> {
            if (method.equals(element)) {
                result.set(Boolean.TRUE);
                return false;
            }
            return true;
        }, s -> s.findMethodsByName(stringValue, true));

        return result.get();
    }

    protected void processMethods(ConvertContext context, Predicate<PsiMethod> processor, Function<PsiClass, PsiMethod[]> methodGetter) {
        for (PsiClass psiClass : getPsiClasses(getParent(context), context)) {
            if (psiClass != null) {
                for (PsiMethod psiMethod : methodGetter.apply(psiClass)) {
                    if (!processor.test(psiMethod)) {
                        return;
                    }
                }
            }
        }
    }

    @Override
    @Nonnull
    public Collection<? extends PsiMethod> getVariants(ConvertContext context) {
        Set<PsiMethod> methodList = new LinkedHashSet<>();
        processMethods(context, new CommonProcessors.CollectProcessor<>(methodList), s -> {
            List<PsiMethod> list = ContainerUtil.findAll(getVariants(s), AbstractMethodResolveConverter::methodSuits);
            return list.toArray(PsiMethod[]::new);
        });
        return methodList;
    }

    protected Collection<PsiMethod> getVariants(PsiClass s) {
        return Arrays.asList(s.getAllMethods());
    }

    public static boolean methodSuits(PsiMethod psiMethod) {
        if (psiMethod.isConstructor()) {
            return false;
        }
        PsiClass containingClass = psiMethod.getContainingClass();
        return containingClass != null && containingClass.isInterface()
            || psiMethod.isPublic() && !psiMethod.isStatic();
    }

    @Override
    public Set<String> getAdditionalVariants() {
        return Collections.singleton(ALL_METHODS);
    }

    @Override
    public PsiMethod fromString(String methodName, ConvertContext context) {
        CommonProcessors.FindFirstProcessor<PsiMethod> processor = new CommonProcessors.FindFirstProcessor<>();
        processMethods(
            context,
            processor,
            s -> {
                PsiMethod method = findMethod(s, methodName, getMethodParams(getParent(context)));
                if (method != null && methodSuits(method)) {
                    return new PsiMethod[]{method};
                }
                return PsiMethod.EMPTY_ARRAY;
            }
        );
        if (processor.isFound()) {
            return processor.getFoundValue();
        }

        processMethods(context, processor, s -> s.findMethodsByName(methodName, true));
        return processor.getFoundValue();
    }

    @Override
    public String toString(PsiMethod method, ConvertContext context) {
        return method.getName();
    }

    public static String getReferenceCanonicalText(String name, @Nullable MethodParams methodParams) {
        StringBuilder sb = new StringBuilder(name);
        if (methodParams == null) {
            sb.append("()");
        }
        else if (methodParams.getXmlTag() != null) {
            sb.append("(");
            List<GenericDomValue<PsiType>> list = methodParams.getMethodParams();
            boolean first = true;
            for (GenericDomValue<PsiType> value : list) {
                if (first) {
                    first = false;
                }
                else {
                    sb.append(", ");
                }
                sb.append(value.getStringValue());
            }
            sb.append(")");
        }
        return sb.toString();
    }

    @Nullable
    public static PsiMethod findMethod(PsiClass psiClass, String methodName, @Nullable MethodParams methodParameters) {
        if (psiClass == null || methodName == null) {
            return null;
        }
        return ContainerUtil.find(
            psiClass.findMethodsByName(methodName, true),
            object -> methodParamsMatchSignature(methodParameters, object)
        );
    }

    public static boolean methodParamsMatchSignature(@Nullable MethodParams params, PsiMethod psiMethod) {
        if (params != null && params.getXmlTag() == null) {
            return true;
        }

        PsiParameter[] parameters = psiMethod.getParameterList().getParameters();
        if (params == null) {
            return parameters.length == 0;
        }

        List<GenericDomValue<PsiType>> methodParams = params.getMethodParams();
        if (methodParams.size() != parameters.length) {
            return false;
        }
        for (int i = 0; i < parameters.length; i++) {
            if (!Comparing.equal(parameters[i].getType(), methodParams.get(i).getValue())) {
                return false;
            }
        }
        return true;
    }

}
