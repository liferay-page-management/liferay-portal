/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.renderer;

import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.ServiceContext;

import java.util.Locale;

import org.osgi.annotation.versioning.ProviderType;

/**
 * Renders the content of a layout in the context of the guest user, without
 * the theme that {@link LayoutPreviewRenderer} wraps it in.
 *
 * @author Balázs Sáfrány-Kovalik
 */
@ProviderType
public interface LayoutContentRenderer {

	public String render(
			Layout layout, Locale locale, long segmentsExperienceId,
			ServiceContext serviceContext)
		throws Exception;

}