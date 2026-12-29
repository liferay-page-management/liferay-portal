/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.js.portlet.extender.internal.portlet.action;

import com.liferay.dynamic.data.mapping.form.renderer.DDMFormRenderer;
import com.liferay.dynamic.data.mapping.form.renderer.DDMFormRenderingContext;
import com.liferay.dynamic.data.mapping.form.values.factory.DDMFormValuesFactory;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMFormFieldType;
import com.liferay.dynamic.data.mapping.model.Value;
import com.liferay.dynamic.data.mapping.storage.DDMFormFieldValue;
import com.liferay.dynamic.data.mapping.storage.DDMFormValues;
import com.liferay.dynamic.data.mapping.util.DDM;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.portlet.PortletURLFactory;
import com.liferay.portal.kernel.portlet.PortletURLFactoryUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.portlet.MockPortletPreferences;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.PortletPreferences;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Georgel Pop
 */
public class PortletExtenderConfigurationActionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(Mockito.mock(Language.class));

		PortletURLFactory portletURLFactory = Mockito.mock(
			PortletURLFactory.class);

		Mockito.when(
			portletURLFactory.create(
				Mockito.any(HttpServletRequest.class),
				Mockito.nullable(String.class), Mockito.anyString())
		).thenReturn(
			new MockLiferayPortletURL()
		);

		PortletURLFactoryUtil portletURLFactoryUtil =
			new PortletURLFactoryUtil();

		portletURLFactoryUtil.setPortletURLFactory(portletURLFactory);
	}

	@Test
	@TestInfo("LPD-123000")
	public void testInclude() throws Exception {
		DDMForm ddmForm = new DDMForm();

		ddmForm.addAvailableLocale(LocaleUtil.US);

		String fieldName = RandomTestUtil.randomString();

		ddmForm.addDDMFormField(
			new DDMFormField(fieldName, DDMFormFieldType.TEXT));

		ddmForm.setDefaultLocale(LocaleUtil.US);

		DDM ddm = Mockito.mock(DDM.class);

		Mockito.when(
			ddm.getDDMForm(Mockito.anyString())
		).thenReturn(
			ddmForm
		);

		DDMFormRenderer ddmFormRenderer = Mockito.mock(DDMFormRenderer.class);

		JSONObject jsonObject = Mockito.mock(JSONObject.class);

		Mockito.when(
			jsonObject.getJSONArray("fields")
		).thenReturn(
			Mockito.mock(JSONArray.class)
		);

		PortletExtenderConfigurationAction portletExtenderConfigurationAction =
			new PortletExtenderConfigurationAction(
				ddm, ddmFormRenderer, Mockito.mock(DDMFormValuesFactory.class),
				jsonObject);

		String value = RandomTestUtil.randomString();

		portletExtenderConfigurationAction.include(
			null, _getMockHttpServletRequest(fieldName, value),
			new MockHttpServletResponse());

		ArgumentCaptor<DDMFormRenderingContext> argumentCaptor =
			ArgumentCaptor.forClass(DDMFormRenderingContext.class);

		Mockito.verify(
			ddmFormRenderer
		).render(
			Mockito.eq(ddmForm), argumentCaptor.capture()
		);

		DDMFormRenderingContext ddmFormRenderingContext =
			argumentCaptor.getValue();

		DDMFormValues ddmFormValues =
			ddmFormRenderingContext.getDDMFormValues();

		List<DDMFormFieldValue> ddmFormFieldValues =
			ddmFormValues.getDDMFormFieldValues();

		DDMFormFieldValue ddmFormFieldValue = ddmFormFieldValues.get(0);

		Assert.assertEquals(fieldName, ddmFormFieldValue.getName());

		Value ddmFormFieldValueValue = ddmFormFieldValue.getValue();

		Assert.assertEquals(
			value, ddmFormFieldValueValue.getString(LocaleUtil.US));

		Assert.assertEquals(
			ddmFormFieldValues.toString(), 1, ddmFormFieldValues.size());
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
			String fieldName, String value)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		PortletPreferences portletPreferences = new MockPortletPreferences();

		portletPreferences.setValue(fieldName, value);
		portletPreferences.setValue(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		mockLiferayPortletRenderRequest.setPreferences(portletPreferences);

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_REQUEST,
			mockLiferayPortletRenderRequest);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLocale(LocaleUtil.US);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockHttpServletRequest;
	}

}