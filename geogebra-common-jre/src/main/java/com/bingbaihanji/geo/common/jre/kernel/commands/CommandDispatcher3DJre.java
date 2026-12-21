/*
 * GeoGebra - Dynamic Mathematics for Everyone
 * Copyright (c) GeoGebra GmbH, Altenbergerstr. 69, 4040 Linz, Austria
 * https://www.geogebra.org
 *
 * This file is licensed by GeoGebra GmbH under the EUPL 1.2 licence and
 * may be used under the EUPL 1.2 in compatible projects (see Article 5
 * and the Appendix of EUPL 1.2 for details).
 * You may obtain a copy of the licence at:
 * https://interoperable-europe.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 *
 * Note: The overall GeoGebra software package is free to use for
 * non-commercial purposes only.
 * See https://www.geogebra.org/license for full licensing details
 */

package com.bingbaihanji.geo.common.jre.kernel.commands;

import com.bingbaihanji.geo.common.geogebra3D.kernel3D.commands.BasicCommandProcessorFactory3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.commands.SpatialCommandProcessorFactory;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessorFactory;

/**
 * Adds 3D support to {@link CommandDispatcherJre}
 */
public class CommandDispatcher3DJre extends CommandDispatcherJre {
	private CommandProcessorFactory spatialCommandProcessorFactory;

	public CommandDispatcher3DJre(Kernel kernel) {
		super(kernel);
	}

	@Override
	public CommandProcessorFactory getSpatialCommandProcessorFactory() {
		if (spatialCommandProcessorFactory == null) {
			spatialCommandProcessorFactory = new SpatialCommandProcessorFactory();
		}
		return spatialCommandProcessorFactory;
	}

	@Override
	public CommandProcessorFactory getBasicCommandProcessorFactory() {
		if (basicFactory == null) {
			basicFactory = new BasicCommandProcessorFactory3D();
		}
		return basicFactory;
	}
}
