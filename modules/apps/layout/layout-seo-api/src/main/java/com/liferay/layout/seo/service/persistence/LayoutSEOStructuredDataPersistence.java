/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.service.persistence;

import com.liferay.layout.seo.exception.NoSuchStructuredDataException;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.portal.kernel.service.persistence.BasePersistence;
import com.liferay.portal.kernel.service.persistence.change.tracking.CTPersistence;

import org.osgi.annotation.versioning.ProviderType;

/**
 * The persistence interface for the layout seo structured data service.
 *
 * <p>
 * Caching information and settings can be found in <code>portal.properties</code>
 * </p>
 *
 * @author Brian Wing Shun Chan
 * @see LayoutSEOStructuredDataUtil
 * @generated
 */
@ProviderType
public interface LayoutSEOStructuredDataPersistence
	extends BasePersistence<LayoutSEOStructuredData>,
			CTPersistence<LayoutSEOStructuredData> {

	/*
	 * NOTE FOR DEVELOPERS:
	 *
	 * Never modify or reference this interface directly. Always use {@link LayoutSEOStructuredDataUtil} to access the layout seo structured data persistence. Modify <code>service.xml</code> and rerun ServiceBuilder to regenerate this interface.
	 */

	/**
	 * Returns the layout seo structured data where companyId = &#63; and classPK = &#63; and type = &#63; or throws a <code>NoSuchStructuredDataException</code> if it could not be found.
	 *
	 * @param companyId the company ID
	 * @param classPK the class pk
	 * @param type the type
	 * @return the matching layout seo structured data
	 * @throws NoSuchStructuredDataException if a matching layout seo structured data could not be found
	 */
	public LayoutSEOStructuredData findByC_C_T(
			long companyId, long classPK, int type)
		throws NoSuchStructuredDataException;

	/**
	 * Returns the layout seo structured data where companyId = &#63; and classPK = &#63; and type = &#63; or returns <code>null</code> if it could not be found, optionally using the finder cache.
	 *
	 * @param companyId the company ID
	 * @param classPK the class pk
	 * @param type the type
	 * @param useFinderCache whether to use the finder cache
	 * @return the matching layout seo structured data, or <code>null</code> if a matching layout seo structured data could not be found
	 */
	public LayoutSEOStructuredData fetchByC_C_T(
		long companyId, long classPK, int type, boolean useFinderCache);

	/**
	 * Removes the layout seo structured data where companyId = &#63; and classPK = &#63; and type = &#63; from the database.
	 *
	 * @param companyId the company ID
	 * @param classPK the class pk
	 * @param type the type
	 * @return the layout seo structured data that was removed
	 */
	public LayoutSEOStructuredData removeByC_C_T(
			long companyId, long classPK, int type)
		throws NoSuchStructuredDataException;

	/**
	 * Returns the number of layout seo structured datas where companyId = &#63; and classPK = &#63; and type = &#63;.
	 *
	 * @param companyId the company ID
	 * @param classPK the class pk
	 * @param type the type
	 * @return the number of matching layout seo structured datas
	 */
	public int countByC_C_T(long companyId, long classPK, int type);

	/**
	 * Creates a new layout seo structured data with the primary key. Does not add the layout seo structured data to the database.
	 *
	 * @param layoutSEOStructuredDataId the primary key for the new layout seo structured data
	 * @return the new layout seo structured data
	 */
	public LayoutSEOStructuredData create(long layoutSEOStructuredDataId);

	/**
	 * Removes the layout seo structured data with the primary key from the database. Also notifies the appropriate model listeners.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data that was removed
	 * @throws NoSuchStructuredDataException if a layout seo structured data with the primary key could not be found
	 */
	public LayoutSEOStructuredData remove(long layoutSEOStructuredDataId)
		throws NoSuchStructuredDataException;

	public LayoutSEOStructuredData updateImpl(
		LayoutSEOStructuredData layoutSEOStructuredData);

	/**
	 * Returns the layout seo structured data with the primary key or throws a <code>NoSuchStructuredDataException</code> if it could not be found.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data
	 * @throws NoSuchStructuredDataException if a layout seo structured data with the primary key could not be found
	 */
	public LayoutSEOStructuredData findByPrimaryKey(
			long layoutSEOStructuredDataId)
		throws NoSuchStructuredDataException;

	/**
	 * Returns the layout seo structured data with the primary key or returns <code>null</code> if it could not be found.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data, or <code>null</code> if a layout seo structured data with the primary key could not be found
	 */
	public LayoutSEOStructuredData fetchByPrimaryKey(
		long layoutSEOStructuredDataId);

	/**
	 * Returns the layout seo structured data where companyId = &#63; and classPK = &#63; and type = &#63; or returns <code>null</code> if it could not be found. Uses the finder cache.
	 *
	 * @param companyId the company ID
	 * @param classPK the class pk
	 * @param type the type
	 * @return the matching layout seo structured data, or <code>null</code> if a matching layout seo structured data could not be found
	 */
	public default LayoutSEOStructuredData fetchByC_C_T(
		long companyId, long classPK, int type) {

		return fetchByC_C_T(companyId, classPK, type, true);
	}

}
// LIFERAY-SERVICE-BUILDER-HASH:1876510650