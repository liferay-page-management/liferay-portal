/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.renderer;

import com.liferay.info.item.InfoItemReference;

import java.util.Locale;

/**
 * Renders an entity as Markdown.
 *
 * <p>
 * The entity is identified by an {@link InfoItemReference} rather than by a
 * primary key alone, so that an implementation rendering an item through a
 * display page can carry the item's own class name and, through an
 * {@link com.liferay.info.item.InfoItemIdentifier}, its version.
 * </p>
 *
 * @author Balázs Sáfrány-Kovalik
 */
public interface MarkdownRenderer {

	public String render(InfoItemReference infoItemReference, Locale locale)
		throws Exception;

}