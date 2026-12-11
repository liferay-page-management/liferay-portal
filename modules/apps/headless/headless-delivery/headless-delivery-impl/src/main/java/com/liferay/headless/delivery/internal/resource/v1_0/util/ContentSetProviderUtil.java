/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.internal.resource.v1_0.util;

import com.liferay.info.collection.provider.InfoCollectionProvider;
import com.liferay.info.collection.provider.SingleFormVariationInfoCollectionProvider;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.petra.function.UnsafeSupplier;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * @author Thiago Buarque
 */
public class ContentSetProviderUtil {

	public static <T> Page<T> getContentSetProvidersPage(
			Group group, LayoutServiceContextHelper layoutServiceContextHelper,
			Pagination pagination, String search,
			Function<T, String> titleFunction,
			UnsafeSupplier<List<T>, Exception> unsafeSupplier, User user)
		throws Exception {

		try (AutoCloseable autoCloseable =
				layoutServiceContextHelper.getServiceContextAutoCloseable(
					group, user)) {

			return getContentSetProvidersPage(
				unsafeSupplier.get(), pagination, search, titleFunction);
		}
	}

	public static <T> Page<T> getContentSetProvidersPage(
		List<T> contentSetProviders, Pagination pagination, String search,
		Function<T, String> titleFunction) {

		if (Validator.isNotNull(search)) {
			String lowerCaseSearch = StringUtil.toLowerCase(search);

			contentSetProviders = ListUtil.filter(
				contentSetProviders,
				contentSetProvider -> {
					String title = titleFunction.apply(contentSetProvider);

					if (title == null) {
						return false;
					}

					String lowerCaseTitle = StringUtil.toLowerCase(title);

					return lowerCaseTitle.contains(lowerCaseSearch);
				});
		}

		contentSetProviders = ListUtil.sort(
			contentSetProviders,
			Comparator.comparing(
				titleFunction,
				Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));

		return Page.of(
			ListUtil.subList(
				contentSetProviders, pagination.getStartPosition(),
				pagination.getEndPosition()),
			pagination, contentSetProviders.size());
	}

	public static String getItemSubtype(
		InfoCollectionProvider<?> infoCollectionProvider) {

		if (!(infoCollectionProvider instanceof
				SingleFormVariationInfoCollectionProvider<?>
					singleFormVariationInfoCollectionProvider)) {

			return null;
		}

		return singleFormVariationInfoCollectionProvider.getFormVariationKey();
	}

}